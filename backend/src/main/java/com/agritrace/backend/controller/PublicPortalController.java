package com.agritrace.backend.controller;

import com.agritrace.backend.common.ApiResponse;
import com.agritrace.backend.dto.portal.PublicChartItem;
import com.agritrace.backend.dto.portal.PublicNotice;
import com.agritrace.backend.dto.portal.PublicNoticePage;
import org.springframework.http.CacheControl;
import com.agritrace.backend.dto.portal.PublicOverview;
import com.agritrace.backend.service.PublicPortalService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/public")
public class PublicPortalController {
    private final PublicPortalService portalService;

    public PublicPortalController(PublicPortalService portalService) {
        this.portalService = portalService;
    }

    @GetMapping("/stats/overview")
    public ApiResponse<PublicOverview> overview() { return ApiResponse.success(portalService.overview()); }

    @GetMapping("/stats/trend")
    public ApiResponse<List<PublicChartItem>> trend() { return ApiResponse.success(portalService.monthlyTrend()); }

    @GetMapping("/stats/categories")
    public ApiResponse<List<PublicChartItem>> categories() { return ApiResponse.success(portalService.categories()); }

    @GetMapping("/stats/regions")
    public ApiResponse<List<PublicChartItem>> regions() { return ApiResponse.success(portalService.regions()); }

    @GetMapping("/notices")
    public ResponseEntity<ApiResponse<List<PublicNotice>>> notices(@RequestParam(defaultValue = "5") int limit) {
        if (limit < 1 || limit > 20) return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
                .body(ApiResponse.error(400, "公告数量须在1到20之间"));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ApiResponse.success(portalService.notices(limit)));
    }

    @GetMapping("/notices/page")
    public ResponseEntity<ApiResponse<PublicNoticePage>> noticePage(
            @RequestParam(defaultValue="1") int pageNum, @RequestParam(defaultValue="10") int pageSize) {
        if (pageNum < 1 || pageNum > 100000 || pageSize < 1 || pageSize > 20)
            return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
                    .body(ApiResponse.error(400, "公告分页参数不正确"));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ApiResponse.success(portalService.noticePage(pageNum, pageSize)));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> invalidParameter(MethodArgumentTypeMismatchException error) {
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
                .body(ApiResponse.error(400, "查询参数不正确"));
    }

    @GetMapping("/notices/{id}")
    public ResponseEntity<ApiResponse<PublicNotice>> notice(@PathVariable long id) {
        if (id <= 0) return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).body(ApiResponse.error(400, "公告编号无效"));
        PublicNotice notice = portalService.notice(id);
        if (notice == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).cacheControl(CacheControl.noStore()).body(ApiResponse.error(404, "公告不存在或当前不可查看"));
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(ApiResponse.success(notice));
    }
}
