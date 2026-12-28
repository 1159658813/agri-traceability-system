package com.agritrace.backend.controller;

import com.agritrace.backend.common.AuthResult;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.dto.admin.AdminNoticeForm;
import com.agritrace.backend.service.AdminNoticeProblem;
import com.agritrace.backend.service.AdminNoticeService;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.vo.admin.AdminNoticePage;
import com.agritrace.backend.vo.auth.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/notices")
public class AdminNoticeController {
    private final AdminNoticeService service;
    private final AuthService auth;

    public AdminNoticeController(AdminNoticeService service, AuthService auth) {
        this.service = service;
        this.auth = auth;
    }

    @GetMapping
    public ResponseEntity<AuthResult<AdminNoticePage>> list(
            @RequestParam(defaultValue="") String status, @RequestParam(defaultValue="") String type,
            @RequestParam(defaultValue="") String keyword, @RequestParam(defaultValue="1") int pageNum,
            @RequestParam(defaultValue="10") int pageSize, HttpServletRequest request) {
        admin(request);
        return ok(service.list(status, type, keyword, pageNum, pageSize));
    }

    @PostMapping
    public ResponseEntity<AuthResult<Void>> create(@RequestBody(required=false) AdminNoticeForm form,
                                                     HttpServletRequest request) {
        service.create(form, admin(request).id());
        return ok(null);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AuthResult<Void>> update(@PathVariable long id, @RequestBody(required=false) AdminNoticeForm form,
                                                     HttpServletRequest request) {
        service.update(id, form, admin(request).id());
        return ok(null);
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<AuthResult<Void>> publish(@PathVariable long id, HttpServletRequest request) {
        service.publish(id, admin(request).id());
        return ok(null);
    }

    @PostMapping("/{id}/withdraw")
    public ResponseEntity<AuthResult<Void>> withdraw(@PathVariable long id, HttpServletRequest request) {
        service.withdraw(id, admin(request).id());
        return ok(null);
    }

    private LoginUser admin(HttpServletRequest request) {
        LoginUser user = AuthSession.getUser(request.getSession(false));
        if (user == null || !auth.isActive(user)) throw new AdminNoticeProblem(401, "请先登录");
        if (!"ADMIN".equals(user.roleCode())) throw new AdminNoticeProblem(403, "没有管理员操作权限");
        return user;
    }

    @ExceptionHandler(AdminNoticeProblem.class)
    public ResponseEntity<AuthResult<Void>> fail(AdminNoticeProblem problem) {
        return ResponseEntity.status(problem.getStatus()).cacheControl(CacheControl.noStore())
                .body(AuthResult.error(problem.getStatus(), problem.getMessage()));
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<AuthResult<Void>> badRequest(Exception error) {
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
                .body(AuthResult.error(400, "公告请求参数或日期格式不正确"));
    }

    private static <T> ResponseEntity<AuthResult<T>> ok(T data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(AuthResult.ok(data));
    }
}
