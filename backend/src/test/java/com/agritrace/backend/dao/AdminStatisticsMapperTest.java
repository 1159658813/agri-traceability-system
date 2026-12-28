package com.agritrace.backend.dao;

import java.time.LocalDateTime;
import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AdminStatisticsMapperTest {
    private String sql(String method, Object params) {
        Configuration configuration = new Configuration();
        configuration.addMapper(AdminStatisticsMapper.class);
        return configuration.getMappedStatement(AdminStatisticsMapper.class.getName() + "." + method)
                .getBoundSql(params).getSql();
    }

    @Test
    void overviewIncludesAllFourStatusesAndSeparatesEnabledAccountsAndPendingApplications() {
        String sql = sql("countOverview", null);
        assertTrue(sql.contains("role_code = 'FARMER' AND status = 1"));
        assertTrue(sql.contains("FROM planting_base WHERE status = 1"));
        assertTrue(sql.contains("FROM agri_product WHERE status = 1"));
        for (String status : new String[]{"DRAFT", "SUBMITTED", "REJECTED", "PUBLISHED"}) {
            assertTrue(sql.contains("status = '" + status + "'"));
        }
        assertTrue(sql.contains("review_status = 'PENDING'"));
        assertFalse(sql.contains("password_hash"));
        assertFalse(sql.contains("phone"));
    }

    @Test
    void categoriesCountProductArchivesRatherThanBatches() {
        String sql = sql("countCategories", null);
        assertTrue(sql.contains("FROM agri_product p"));
        assertTrue(sql.contains("GROUP BY c.id, c.category_name"));
        assertFalse(sql.contains("trace_batch"));
        assertFalse(sql.contains("status = 1"));
    }

    @Test
    void trendUsesPublishedAtAndParameterizedHalfOpenRange() {
        String sql = sql("countPublishedByMonth", Map.of(
                "start", LocalDateTime.of(2026, 10, 1, 0, 0),
                "end", LocalDateTime.of(2027, 1, 1, 0, 0)));
        assertTrue(sql.contains("status = 'PUBLISHED'"));
        assertTrue(sql.contains("published_at >= ? AND published_at < ?"));
        assertFalse(sql.contains("created_at"));
    }

    @Test
    void logisticsUsesOnlyPublishedLogisticsEvents() {
        String sql = sql("countLogisticsTypes", null);
        assertTrue(sql.contains("FROM published_logistics_event l"));
        assertTrue(sql.contains("t.status = 'PUBLISHED'"));
        assertTrue(sql.contains("GROUP BY l.event_type"));
        assertFalse(sql.contains("circulation_record"));
        assertFalse(sql.contains("logistics_no"));
    }
}
