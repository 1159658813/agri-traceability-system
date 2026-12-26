package com.agritrace.backend.controller;

import com.agritrace.backend.common.AuthResult;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.dto.farmer.PublishedLogisticsForm;
import com.agritrace.backend.service.FarmerRecordProblem;
import com.agritrace.backend.service.PublishedLogisticsService;
import com.agritrace.backend.vo.auth.LoginUser;
import com.agritrace.backend.vo.farmer.PublishedLogisticsRow;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/farmer/batches/{batchId}/records/logistics")
public class PublishedLogisticsController {
    private final PublishedLogisticsService service;

    public PublishedLogisticsController(PublishedLogisticsService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<AuthResult<List<PublishedLogisticsRow>>> list(HttpServletRequest request,
            @PathVariable Long batchId) {
        return ok(service.list(farmerId(request), batchId));
    }

    @PostMapping
    public ResponseEntity<AuthResult<Void>> append(HttpServletRequest request,
            @PathVariable Long batchId, @RequestBody(required = false) PublishedLogisticsForm form) {
        service.append(farmerId(request), batchId, form);
        return ok(null);
    }

    @ExceptionHandler(FarmerRecordProblem.class)
    public ResponseEntity<AuthResult<Void>> fail(FarmerRecordProblem problem) {
        return ResponseEntity.status(problem.getCode()).cacheControl(CacheControl.noStore())
                .body(AuthResult.error(problem.getCode(), problem.getMessage()));
    }

    private Long farmerId(HttpServletRequest request) {
        LoginUser user = AuthSession.getUser(request.getSession(false));
        if (user == null || !"FARMER".equals(user.roleCode())) {
            throw new FarmerRecordProblem(403, "当前账号没有操作权限");
        }
        return user.id();
    }

    private <T> ResponseEntity<AuthResult<T>> ok(T data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(AuthResult.ok(data));
    }
}
