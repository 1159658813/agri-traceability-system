package com.agritrace.backend.service;

import com.agritrace.backend.dao.AdminLogisticsMapper;
import com.agritrace.backend.dto.admin.AdminLogisticsQuery;
import com.agritrace.backend.vo.admin.AdminLogisticsPage;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminLogisticsService {
    private static final Set<String> EVENT_TYPES = Set.of("包装", "出库", "运输", "到达", "签收", "其他");
    private final AdminLogisticsMapper mapper;

    public AdminLogisticsService(AdminLogisticsMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public AdminLogisticsPage list(Long batchId, String keyword, String farmer, String eventType,
                                   String fromDate, String toDate, int pageNum, int pageSize) {
        if (pageNum < 1 || pageNum > 100000 || pageSize < 1 || pageSize > 50) {
            throw new AdminLogisticsProblem(400, "分页参数不正确");
        }
        if (batchId != null && batchId < 1) {
            throw new AdminLogisticsProblem(400, "批次编号不正确");
        }
        String batchKeyword = clean(keyword, 100, "批次关键词");
        String farmerKeyword = clean(farmer, 80, "农户关键词");
        String type = clean(eventType, 40, "物流事件类型");
        if (type != null && !EVENT_TYPES.contains(type)) {
            throw new AdminLogisticsProblem(400, "物流事件类型不正确");
        }

        LocalDate from = parseDate(fromDate);
        LocalDate to = parseDate(toDate);
        if (from != null && to != null && from.isAfter(to)) {
            throw new AdminLogisticsProblem(400, "开始日期不能晚于结束日期");
        }
        // 表中的事件时间为秒精度，结束日期包括当天最后一秒。
        AdminLogisticsQuery query = new AdminLogisticsQuery(batchId, batchKeyword, farmerKeyword, type,
                from == null ? null : from.atStartOfDay(),
                to == null ? null : to.atTime(LocalTime.of(23, 59, 59)));
        long offset = ((long) pageNum - 1) * pageSize;
        long total = mapper.count(query);
        if (offset >= total) {
            return new AdminLogisticsPage(total, pageNum, pageSize, List.of());
        }
        return new AdminLogisticsPage(total, pageNum, pageSize, mapper.list(query, pageSize, offset));
    }

    private String clean(String value, int maxLength, String field) {
        if (value == null || value.isBlank()) return null;
        String text = value.trim();
        if (text.length() > maxLength) {
            throw new AdminLogisticsProblem(400, field + "最多" + maxLength + "个字符");
        }
        return text;
    }

    private LocalDate parseDate(String value) {
        String text = clean(value, 10, "事件日期");
        if (text == null) return null;
        try {
            LocalDate date = LocalDate.parse(text);
            if (date.getYear() < 1000 || date.getYear() > 9999) {
                throw new AdminLogisticsProblem(400, "事件日期超出有效范围");
            }
            return date;
        } catch (DateTimeParseException error) {
            throw new AdminLogisticsProblem(400, "事件日期格式不正确，应为 yyyy-MM-dd");
        }
    }
}
