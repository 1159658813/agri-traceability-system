package com.agritrace.backend.service;

import com.agritrace.backend.dao.AdminStatisticsMapper;
import com.agritrace.backend.vo.admin.AdminStatisticsCounts;
import com.agritrace.backend.vo.admin.AdminStatisticsItem;
import com.agritrace.backend.vo.admin.AdminStatisticsOverview;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminStatisticsService {
    private final AdminStatisticsMapper mapper;

    public AdminStatisticsService(AdminStatisticsMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public AdminStatisticsOverview overview() {
        AdminStatisticsCounts counts = mapper.countOverview();
        List<AdminStatisticsItem> categories = mapper.countCategories();
        List<AdminStatisticsItem> logistics = mapper.countLogisticsTypes();
        long total = logistics.stream().mapToLong(AdminStatisticsItem::value).sum();
        return new AdminStatisticsOverview(counts, categories, total, logistics);
    }

    @Transactional(readOnly = true)
    public List<AdminStatisticsItem> trend(int months) {
        return trendForMonth(months, YearMonth.now());
    }

    // 使用服务端月份，包含当前月；区间为左闭右开。
    List<AdminStatisticsItem> trendForMonth(int months, YearMonth currentMonth) {
        if (months != 3 && months != 6 && months != 12) {
            throw new IllegalArgumentException("统计月份仅支持3、6、12");
        }
        YearMonth first = currentMonth.minusMonths(months - 1L);
        Map<String, Long> values = new HashMap<>();
        for (AdminStatisticsItem item : mapper.countPublishedByMonth(
                first.atDay(1).atStartOfDay(), currentMonth.plusMonths(1).atDay(1).atStartOfDay())) {
            values.put(item.name(), item.value());
        }
        List<AdminStatisticsItem> result = new ArrayList<>(months);
        for (int i = 0; i < months; i++) {
            String name = first.plusMonths(i).toString();
            result.add(new AdminStatisticsItem(name, values.getOrDefault(name, 0L)));
        }
        return List.copyOf(result);
    }
}
