package com.agritrace.backend.controller;

import com.agritrace.backend.common.AuthResult;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.service.AdminArchiveService;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.vo.admin.AdminArchivePage;
import com.agritrace.backend.vo.auth.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/archives")
public class AdminArchiveController {
    private final AdminArchiveService service;
    private final AuthService auth;

    public AdminArchiveController(AdminArchiveService service, AuthService auth) {
        this.service = service;
        this.auth = auth;
    }

    @GetMapping
    public ResponseEntity<AuthResult<AdminArchivePage>> list(
            @RequestParam(defaultValue = "BATCH") String kind,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "1") String pageNum,
            @RequestParam(defaultValue = "10") String pageSize,
            HttpServletRequest request) {
        LoginUser user = AuthSession.getUser(request.getSession(false));
        if (user == null || !auth.isActive(user)) return error(401, "请先登录");
        if (!"ADMIN".equals(user.roleCode())) return error(403, "没有管理员操作权限");
        try {
            return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                    .body(AuthResult.ok(service.list(kind, keyword, status,
                            Integer.parseInt(pageNum), Integer.parseInt(pageSize))));
        } catch (NumberFormatException e) {
            return error(400, "分页参数不正确");
        } catch (IllegalArgumentException e) {
            return error(400, e.getMessage());
        }
    }

    private static ResponseEntity<AuthResult<AdminArchivePage>> error(int status, String message) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(AuthResult.error(status, message));
    }
}
