package com.agritrace.backend.controller;

import com.agritrace.backend.common.AuthResult;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.service.AdminLogisticsProblem;
import com.agritrace.backend.service.AdminLogisticsService;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.vo.admin.AdminLogisticsPage;
import com.agritrace.backend.vo.auth.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/logistics")
public class AdminLogisticsController {
    private final AdminLogisticsService service;
    private final AuthService authService;

    public AdminLogisticsController(AdminLogisticsService service, AuthService authService) {
        this.service = service;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<AuthResult<AdminLogisticsPage>> list(
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String farmer,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize,
            HttpServletRequest request) {
        checkAdmin(request);
        AdminLogisticsPage page = service.list(batchId, keyword, farmer, eventType, fromDate, toDate, pageNum, pageSize);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(AuthResult.ok(page));
    }

    private void checkAdmin(HttpServletRequest request) {
        LoginUser user = AuthSession.getUser(request.getSession(false));
        if (user == null || !authService.isActive(user)) {
            throw new AdminLogisticsProblem(401, "请先登录");
        }
        if (!"ADMIN".equals(user.roleCode())) {
            throw new AdminLogisticsProblem(403, "没有管理员操作权限");
        }
    }

    @ExceptionHandler(AdminLogisticsProblem.class)
    public ResponseEntity<AuthResult<Void>> fail(AdminLogisticsProblem error) {
        return ResponseEntity.status(error.getStatus()).cacheControl(CacheControl.noStore())
                .body(AuthResult.error(error.getStatus(), error.getMessage()));
    }
}
