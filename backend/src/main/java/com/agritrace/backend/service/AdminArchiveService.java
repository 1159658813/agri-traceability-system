package com.agritrace.backend.service;

import com.agritrace.backend.dao.AdminArchiveMapper;
import com.agritrace.backend.vo.admin.AdminArchivePage;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminArchiveService {
    private static final Set<String> KINDS = Set.of("PRODUCT", "BATCH", "FARM", "HARVEST", "QUALITY", "CIRCULATION");
    private static final Set<String> BATCH_STATUS = Set.of("", "DRAFT", "SUBMITTED", "PUBLISHED", "REJECTED");
    private final AdminArchiveMapper mapper;

    public AdminArchiveService(AdminArchiveMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public AdminArchivePage list(String kind, String keyword, String status, int page, int size) {
        if (kind == null || !KINDS.contains(kind)) throw new IllegalArgumentException("档案类型不正确");
        String q = keyword == null ? "" : keyword.trim();
        String s = status == null ? "" : status.trim();
        Set<String> allowed = switch (kind) {
            case "PRODUCT" -> Set.of("", "ENABLED", "DISABLED");
            case "QUALITY" -> Set.of("", "PENDING", "PASS", "FAIL");
            default -> BATCH_STATUS;
        };
        if (!allowed.contains(s)) throw new IllegalArgumentException("筛选状态不正确");
        if (q.length() > 100 || page < 1 || page > 100000 || size < 1 || size > 50)
            throw new IllegalArgumentException("查询参数不正确");
        long offset = ((long) page - 1) * size;
        long total = mapper.count(kind, q, s);
        return new AdminArchivePage(total, offset >= total ? List.of() : mapper.list(kind, q, s, size, offset));
    }
}
