package com.agritrace.backend.service;

import com.agritrace.backend.dao.AdminBatchReviewMapper;
import com.agritrace.backend.dao.CompletenessReviewMapper;
import com.agritrace.backend.dao.FarmerBatchMapper;
import com.agritrace.backend.dao.PublicTraceMapper;
import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PublicationMapperTest {
    @Test
    void registeredMappersShareOwnerScopedFactsAndSampleRecognition() {
        var configuration = new Configuration();
        configuration.addMapper(CompletenessReviewMapper.class);
        configuration.addMapper(AdminBatchReviewMapper.class);
        configuration.addMapper(PublicTraceMapper.class);
        configuration.addMapper(FarmerBatchMapper.class);
        var admin = sql(configuration, CompletenessReviewMapper.class, "factsForAdmin");
        var farmer = sql(configuration, CompletenessReviewMapper.class, "factsForFarmer");
        assertEquals(admin + " AND t.owner_id = ?", farmer);
        var keys = sql(configuration, CompletenessReviewMapper.class, "qualityPhotoKeys");
        assertTrue(keys.contains("t.owner_id = a.uploaded_by"));
        assertTrue(keys.contains("a.related_id = ?"));
        assertTrue(keys.contains("a.related_type = 'QUALITY'"));
        var gate = sql(configuration, AdminBatchReviewMapper.class, "canPublish");
        assertFalse(gate.contains("【演示】"));
        assertTrue(gate.contains("u.status = 1"));
        for (String statement : new String[]{
                sql(configuration, AdminBatchReviewMapper.class, "isSample"),
                sql(configuration, PublicTraceMapper.class, "findPublished"),
                sql(configuration, FarmerBatchMapper.class, "list")}) {
            assertTrue(statement.contains("【样例批次】"));
            assertTrue(statement.contains("【演示测试】"));
        }
    }
    private String sql(Configuration config, Class<?> mapper, String method) {
        return config.getMappedStatement(mapper.getName() + "." + method)
                .getBoundSql(Map.of()).getSql().replaceAll("\\s+", " ").trim();
    }
}
