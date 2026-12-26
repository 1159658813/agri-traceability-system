package com.agritrace.backend.dao;

import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FarmerWorkspaceMapperTest {
    private final Configuration configuration = new Configuration();

    FarmerWorkspaceMapperTest() {
        configuration.addMapper(FarmerWorkspaceMapper.class);
        configuration.addMapper(FarmerBatchMapper.class);
    }

    @Test
    void countAndListShareOwnerAndStatusConditions() {
        var parameters = Map.of("farmerId", 11L, "status", "REJECTED", "size", 10, "offset", 0L);
        for (String method : new String[]{"count", "list"}) {
            String sql = sql(FarmerBatchMapper.class, method, parameters);
            assertOwnerConditions(sql);
            assertTrue(sql.contains("(? = 'ALL' OR t.status = ?)"));
        }
    }

    @Test
    void overviewCountsEveryStatusAndSortsByTime() {
        var parameters = Map.of("ownerId", 11L);
        String counts = sql(FarmerWorkspaceMapper.class, "countStatuses", parameters);
        assertOwnerConditions(counts);
        for (String status : new String[]{"DRAFT", "SUBMITTED", "REJECTED", "PUBLISHED"}) {
            assertTrue(counts.contains("t.status = '" + status + "'"));
        }
        String recent = sql(FarmerWorkspaceMapper.class, "recentBatches", parameters);
        assertOwnerConditions(recent);
        assertTrue(recent.contains("ORDER BY t.updated_at DESC, t.id DESC"));
        assertTrue(recent.contains("LIMIT 10"));
    }

    @Test
    void recentLogisticsIsLimitedToOwnedPublishedBatches() {
        String sql = sql(FarmerWorkspaceMapper.class, "recentLogistics", Map.of("ownerId", 11L));
        assertOwnerConditions(sql);
        assertTrue(sql.contains("t.status = 'PUBLISHED'"));
        assertTrue(sql.contains("ORDER BY l.created_at DESC, l.id DESC"));
        assertTrue(sql.contains("LIMIT 5"));
        for (String column : new String[]{"detail_place", "logistics_no", "created_by", "remark", "request_key"}) {
            assertFalse(sql.contains(column), column);
        }
    }

    private String sql(Class<?> mapper, String method, Map<String, ?> parameters) {
        return configuration.getMappedStatement(mapper.getName() + "." + method)
                .getBoundSql(parameters).getSql();
    }

    private void assertOwnerConditions(String sql) {
        assertTrue(sql.contains("p.owner_id = ?"));
        assertTrue(sql.contains("b.owner_id = ?"));
        assertTrue(sql.contains("t.owner_id = ?"));
    }
}
