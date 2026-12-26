package com.agritrace.backend.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class TracePhotoStorage {
    private static final Logger log = LoggerFactory.getLogger(TracePhotoStorage.class);
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final long MAX_PIXELS = 16_000_000;
    private static final int MAX_SIDE = 8000;
    private static final int OUTPUT_SIDE = 2400;
    private static final String PREFIX = "TRACE_PHOTOS/";
    private final Path root;

    public TracePhotoStorage(@Value("${agritrace.photo-directory:${user.home}/.agri-traceability/trace-photos}") String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new TracePhotoProblem(400, "请选择一张照片");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new TracePhotoProblem(413, "照片不能超过5MB");
        }

        // 解码并重新编码，不直接保存上传的字节、扩展名或 EXIF 元数据。
        BufferedImage source = decode(file);
        BufferedImage image = resize(source);
        String name = UUID.randomUUID() + ".jpg";
        String key = PREFIX + name;
        Path destination = root.resolve(name);
        boolean created = false;
        try {
            Files.createDirectories(root);
            Files.createFile(destination);
            created = true;
            writeJpeg(image, destination);
            return key;
        } catch (IOException | RuntimeException ex) {
            if (created) remove(key);
            log.warn("溯源照片写入失败", ex);
            throw new TracePhotoProblem(500, "照片保存失败，请检查服务端存储");
        } finally {
            source.flush();
            image.flush();
        }
    }

    private BufferedImage decode(MultipartFile file) {
        // MultipartFile 已受 Servlet 请求体大小限制，ImageIO 再核验真实格式及像素数。
        try (InputStream stream = file.getInputStream();
             ImageInputStream input = ImageIO.createImageInputStream(stream)) {
            if (input == null) throw invalidImage();
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalidImage();
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!"jpeg".equals(format) && !"png".equals(format)) throw invalidImage();
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || width > MAX_SIDE || height > MAX_SIDE
                        || (long) width * height > MAX_PIXELS) {
                    throw new TracePhotoProblem(400, "图片尺寸过大，请缩小后上传（不超过1600万像素）");
                }
                BufferedImage image = reader.read(0);
                if (image == null) throw invalidImage();
                return image;
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException ex) {
            if (ex instanceof TracePhotoProblem problem) throw problem;
            throw invalidImage();
        }
    }

    private BufferedImage resize(BufferedImage source) {
        double scale = Math.min(1d, (double) OUTPUT_SIDE / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, width, height);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(source, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }
        return image;
    }

    private void writeJpeg(BufferedImage image, Path destination) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (var stream = Files.newOutputStream(destination, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
             ImageOutputStream output = ImageIO.createImageOutputStream(stream)) {
            if (output == null) throw new IOException("ImageOutputStream unavailable");
            writer.setOutput(output);
            ImageWriteParam params = writer.getDefaultWriteParam();
            params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionQuality(0.88f);
            writer.write(null, new IIOImage(image, null, null), params);
        } finally {
            writer.dispose();
        }
    }

    public Path find(String key) {
        if (key == null || !key.matches("TRACE_PHOTOS/[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}\\.jpg")) {
            throw missingImage();
        }
        Path path = root.resolve(key.substring(PREFIX.length())).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            throw missingImage();
        }
        return path;
    }

    public void remove(String key) {
        try {
            Files.deleteIfExists(find(key));
        } catch (TracePhotoProblem ex) {
            // 文件已缺失时无需再次清理。
        } catch (IOException ex) {
            log.warn("溯源照片文件清理失败，请检查本地存储", ex);
        }
    }

    private TracePhotoProblem invalidImage() {
        return new TracePhotoProblem(400, "请选择有效的 JPG 或 PNG 图片");
    }

    private TracePhotoProblem missingImage() {
        return new TracePhotoProblem(404, "照片不存在或无权查看");
    }
}
