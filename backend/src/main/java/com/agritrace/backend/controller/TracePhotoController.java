package com.agritrace.backend.controller;

import com.agritrace.backend.common.AuthResult;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.service.TracePhotoProblem;
import com.agritrace.backend.service.TracePhotoService;
import com.agritrace.backend.vo.attachment.BatchPhoto;
import com.agritrace.backend.vo.attachment.PublicPhoto;
import com.agritrace.backend.vo.auth.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.file.Path;
import java.util.List;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class TracePhotoController {
    private final TracePhotoService service;

    public TracePhotoController(TracePhotoService service) {
        this.service = service;
    }

    @GetMapping("/api/farmer/batches/{batchId}/photos")
    public ResponseEntity<AuthResult<List<BatchPhoto>>> farmerList(@PathVariable Long batchId,
                                                                     HttpServletRequest request) {
        return ok(service.listFarmer(requireRole(request, "FARMER").id(), batchId));
    }

    @PostMapping(value = "/api/farmer/batches/{batchId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AuthResult<Void>> upload(@PathVariable Long batchId,
            @RequestParam String relatedType, @RequestParam(required = false) Long relatedId,
            @RequestParam(defaultValue = "false") boolean publicVisible,
            @RequestParam("file") MultipartFile file, HttpServletRequest request) {
        service.upload(requireRole(request, "FARMER").id(), batchId, relatedType,
                relatedId, publicVisible, file);
        return ok(null);
    }

    @DeleteMapping("/api/farmer/batches/{batchId}/photos/{photoId}")
    public ResponseEntity<AuthResult<Void>> delete(@PathVariable Long batchId, @PathVariable Long photoId,
                                                 HttpServletRequest request) {
        service.delete(requireRole(request, "FARMER").id(), batchId, photoId);
        return ok(null);
    }

    @GetMapping("/api/farmer/batches/{batchId}/photos/{photoId}")
    public ResponseEntity<FileSystemResource> farmerPhoto(@PathVariable Long batchId, @PathVariable Long photoId,
                                                          HttpServletRequest request) {
        return image(service.farmerPhoto(requireRole(request, "FARMER").id(), batchId, photoId));
    }

    @GetMapping("/api/admin/batches/{batchId}/photos")
    public ResponseEntity<AuthResult<List<BatchPhoto>>> adminList(@PathVariable Long batchId,
                                                                  HttpServletRequest request) {
        requireRole(request, "ADMIN");
        return ok(service.listAdmin(batchId));
    }

    @GetMapping("/api/admin/batches/{batchId}/photos/{photoId}")
    public ResponseEntity<FileSystemResource> adminPhoto(@PathVariable Long batchId, @PathVariable Long photoId,
                                                         HttpServletRequest request) {
        requireRole(request, "ADMIN");
        return image(service.adminPhoto(batchId, photoId));
    }

    @GetMapping("/api/public/traces/{traceCode}/photos")
    public ResponseEntity<AuthResult<List<PublicPhoto>>> publicList(@PathVariable String traceCode) {
        return ok(service.listPublic(traceCode));
    }

    @GetMapping("/api/public/traces/{traceCode}/photos/{photoId}")
    public ResponseEntity<FileSystemResource> publicPhoto(@PathVariable String traceCode, @PathVariable Long photoId) {
        return image(service.publicPhoto(traceCode, photoId));
    }

    // AuthInterceptor 先验证账号有效性及写请求的 CSRF；此处再次明确各接口的角色。
    private LoginUser requireRole(HttpServletRequest request, String role) {
        LoginUser user = AuthSession.getUser(request.getSession(false));
        if (user == null) throw new TracePhotoProblem(401, "请先登录");
        if (!role.equals(user.roleCode())) throw new TracePhotoProblem(403, "当前账号没有操作权限");
        return user;
    }

    private ResponseEntity<FileSystemResource> image(Path path) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_JPEG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=trace-photo.jpg")
                .header("X-Content-Type-Options", "nosniff")
                .body(new FileSystemResource(path));
    }

    private static <T> ResponseEntity<AuthResult<T>> ok(T data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(AuthResult.ok(data));
    }

    @ExceptionHandler(TracePhotoProblem.class)
    public ResponseEntity<AuthResult<Void>> fail(TracePhotoProblem problem) {
        return ResponseEntity.status(problem.getStatus()).cacheControl(CacheControl.noStore())
                .body(AuthResult.error(problem.getStatus(), problem.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<AuthResult<Void>> tooLarge(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(413).cacheControl(CacheControl.noStore())
                .body(AuthResult.error(413, "照片不能超过5MB"));
    }
}
