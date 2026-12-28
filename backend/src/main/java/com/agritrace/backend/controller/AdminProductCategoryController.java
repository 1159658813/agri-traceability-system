package com.agritrace.backend.controller;

import com.agritrace.backend.common.AuthResult;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.dto.admin.AdminProductCategoryForm;
import com.agritrace.backend.service.AdminProductCategoryProblem;
import com.agritrace.backend.service.AdminProductCategoryService;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.vo.admin.AdminProductCategoryRow;
import com.agritrace.backend.vo.auth.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/product-categories")
public class AdminProductCategoryController {
    private final AdminProductCategoryService service;
    private final AuthService auth;

    public AdminProductCategoryController(AdminProductCategoryService service, AuthService auth) {
        this.service = service;
        this.auth = auth;
    }

    @GetMapping
    public ResponseEntity<AuthResult<List<AdminProductCategoryRow>>> list(HttpServletRequest request) {
        admin(request);
        return ok(service.list());
    }

    @PostMapping
    public ResponseEntity<AuthResult<Void>> create(@RequestBody(required=false) AdminProductCategoryForm form,
                                                   HttpServletRequest request) {
        admin(request);
        service.create(form);
        return ok(null);
    }

    private void admin(HttpServletRequest request) {
        LoginUser user = AuthSession.getUser(request.getSession(false));
        if (user == null || !auth.isActive(user)) throw new AdminProductCategoryProblem(401, "请先登录");
        if (!"ADMIN".equals(user.roleCode())) throw new AdminProductCategoryProblem(403, "没有管理员操作权限");
    }

    @ExceptionHandler(AdminProductCategoryProblem.class)
    public ResponseEntity<AuthResult<Void>> fail(AdminProductCategoryProblem problem) {
        return ResponseEntity.status(problem.getStatus()).cacheControl(CacheControl.noStore())
                .body(AuthResult.error(problem.getStatus(), problem.getMessage()));
    }

    private static <T> ResponseEntity<AuthResult<T>> ok(T data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(AuthResult.ok(data));
    }
}
