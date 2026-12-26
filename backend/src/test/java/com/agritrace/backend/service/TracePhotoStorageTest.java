package com.agritrace.backend.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;

class TracePhotoStorageTest {
    @TempDir
    Path directory;
    private TracePhotoStorage storage;

    @BeforeEach
    void setup() {
        storage = new TracePhotoStorage(directory.toString());
    }

    @Test
    void storesReencodedJpegWithoutOriginalFilename() throws Exception {
        byte[] png = picture("png", 30, 20);
        String key = storage.store(new MockMultipartFile("file", "../../private-name.png", "image/png", png));
        assertTrue(key.matches("TRACE_PHOTOS/[a-f0-9-]{36}\\.jpg"));
        Path path = storage.find(key);
        assertEquals(directory, path.getParent());
        byte[] bytes = Files.readAllBytes(path);
        assertEquals(0xff, bytes[0] & 0xff);
        assertEquals(0xd8, bytes[1] & 0xff);
        assertEquals(30, ImageIO.read(path.toFile()).getWidth());
        assertFalse(key.contains("private-name"));
        storage.remove(key);
        assertFalse(Files.exists(path));
    }

    @Test
    void acceptsActualJpegAndResizesLargeImage() throws Exception {
        String key = storage.store(new MockMultipartFile("file", "photo.jpg", "image/jpeg", picture("jpeg", 2500, 10)));
        BufferedImage result = ImageIO.read(storage.find(key).toFile());
        assertEquals(2400, result.getWidth());
        assertEquals(10, result.getHeight());
    }

    @Test
    void rejectsSpoofedOrUnsupportedFormat() throws Exception {
        assertStatus(400, new MockMultipartFile("file", "fake.jpg", "image/jpeg", "<svg/>".getBytes()));
        assertStatus(400, new MockMultipartFile("file", "fake.png", "image/png", picture("gif", 10, 10)));
        assertStatus(400, new MockMultipartFile("file", "empty.png", "image/png", new byte[0]));
        try (var files = Files.list(directory)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void rejectsOversizedFileAndExcessiveDimensions() throws Exception {
        assertStatus(413, new MockMultipartFile("file", "large.jpg", "image/jpeg", new byte[5 * 1024 * 1024 + 1]));
        assertStatus(400, new MockMultipartFile("file", "wide.png", "image/png", picture("png", 8001, 1)));
    }

    @Test
    void arbitraryPathsAndMissingFilesAreNotReadable() {
        for (String key : new String[]{"../../application.yml", "TRACE_PHOTOS/../private-proofs/a.jpg",
                "PRIVATE_PROOFS/abc.jpg", "https://example.com/test.jpg",
                "TRACE_PHOTOS/00000000-0000-0000-0000-000000000000.jpg"}) {
            assertEquals(404, assertThrows(TracePhotoProblem.class, () -> storage.find(key)).getStatus());
        }
    }

    private void assertStatus(int status, MockMultipartFile file) {
        assertEquals(status, assertThrows(TracePhotoProblem.class, () -> storage.store(file)).getStatus());
    }

    private byte[] picture(String format, int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(image, format, output));
        image.flush();
        return output.toByteArray();
    }
}
