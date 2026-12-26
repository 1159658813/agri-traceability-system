package com.agritrace.backend.dao;

import com.agritrace.backend.dto.admin.AdminLogisticsQuery;
import java.time.LocalDateTime;
import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdminLogisticsMapperTest {
    @Test
    void optionalFiltersUseParametersAndIdenticalWhereClauseForCountAndList() {
        Configuration config = new Configuration();
        config.addMapper(AdminLogisticsMapper.class);
        String key = AdminLogisticsMapper.class.getName();
        var query = new AdminLogisticsQuery(27L, "BT_%", "农户", "到达",
                LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2026, 12, 26, 23, 59, 59));
        var params = Map.of("query", query, "pageSize", 20, "offset", 0L);
        var countSql = config.getMappedStatement(key + ".count").getBoundSql(params).getSql();
        var listSql = config.getMappedStatement(key + ".list").getBoundSql(params).getSql();
        assertTrue(countSql.contains("t.status = 'PUBLISHED'"));
        assertTrue(countSql.contains("t.id = ?"));
        assertTrue(countSql.contains("LOCATE(?, t.batch_no)"));
        assertTrue(countSql.contains("LOCATE(?, t.trace_code)"));
        assertTrue(countSql.contains("LOCATE(?, owner_account.username)"));
        assertTrue(countSql.contains("l.event_type = ?"));
        assertTrue(countSql.contains("l.event_at >= ?"));
        assertTrue(countSql.contains("l.event_at <= ?"));
        assertFalse(countSql.contains("BT_%"));
        assertTrue(listSql.contains(countSql.substring(countSql.indexOf("FROM published_logistics_event")).trim()));
        assertTrue(listSql.contains("ORDER BY l.created_at DESC, l.id DESC"));
        assertTrue(listSql.contains("LIMIT ? OFFSET ?"));
        assertTrue(listSql.contains("l.created_by"));
        assertFalse(listSql.contains("password_hash"));
        assertFalse(listSql.contains("request_key"));
        assertFalse(listSql.contains("phone"));
    }

    @Test
    void noFiltersStillRestrictPublishedBatchesAndAllowHistoricalAccounts() {
        Configuration config = new Configuration();
        config.addMapper(AdminLogisticsMapper.class);
        var query = new AdminLogisticsQuery(null, null, null, null, null, null);
        String sql = config.getMappedStatement(AdminLogisticsMapper.class.getName() + ".list")
                .getBoundSql(Map.of("query", query, "pageSize", 20, "offset", 0L)).getSql();
        assertTrue(sql.contains("t.status = 'PUBLISHED'"));
        assertFalse(sql.contains("LOCATE("));
        assertFalse(sql.contains("owner_account.status"));
        assertFalse(sql.contains("recorder.status"));
        assertTrue(sql.contains("LIMIT ? OFFSET ?"));
    }
}
