package com.agritrace.backend.controller;

import com.agritrace.backend.common.AuthResult;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.service.AdminStatisticsService;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.vo.admin.AdminStatisticsItem;
import com.agritrace.backend.vo.admin.AdminStatisticsOverview;
import com.agritrace.backend.vo.auth.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/statistics")
public class AdminStatisticsController {
    private final AdminStatisticsService service;
    private final AuthService authService;

    public AdminStatisticsController(AdminStatisticsService service, AuthService authService) {
        this.service = service;
        this.authService = authService;
    }

    @GetMapping("/overview")
    public ResponseEntity<AuthResult<AdminStatisticsOverview>> overview(HttpServletRequest request) {
        int status = accessStatus(request);
        if (status != 200) return denied(status);
        return ok(service.overview());
    }

    @GetMapping("/trend")
    public ResponseEntity<AuthResult<List<AdminStatisticsItem>>> trend(
            @RequestParam(defaultValue = "6") String months, HttpServletRequest request) {
        int status = accessStatus(request);
        if (status != 200) return denied(status);
        if (!List.of("3", "6", "12").contains(months)) {
            return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
                    .body(AuthResult.error(400, "统计月份仅支持3、6、12"));
        }
        return ok(service.trend(Integer.parseInt(months)));
    }

    private int accessStatus(HttpServletRequest request) {
        LoginUser user = AuthSession.getUser(request.getSession(false));
        if (user == null || !authService.isActive(user)) return 401;
        return "ADMIN".equals(user.roleCode()) ? 200 : 403;
    }

    private static <T> ResponseEntity<AuthResult<T>> denied(int status) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore())
                .body(AuthResult.error(status, status == 401 ? "请先登录" : "没有管理员操作权限"));
    }

    private static <T> ResponseEntity<AuthResult<T>> ok(T data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(AuthResult.ok(data));
    }
}
