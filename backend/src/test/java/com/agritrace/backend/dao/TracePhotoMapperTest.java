package com.agritrace.backend.dao;

import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TracePhotoMapperTest {
    private final Configuration configuration = new Configuration();

    TracePhotoMapperTest() {
        configuration.addMapper(TracePhotoMapper.class);
        configuration.addMapper(PublicTraceMapper.class);
    }

    @Test
    void ownerLockAndRecordRelationAreExplicit() {
        String lock = sql(TracePhotoMapper.class, "lockOwnedStatus");
        assertTrue(lock.contains("t.owner_id = ?"));
        assertTrue(lock.contains("p.owner_id = t.owner_id"));
        assertTrue(lock.contains("b.owner_id = t.owner_id"));
        assertTrue(lock.contains("FOR UPDATE"));
        for (String method : new String[]{"farmExists", "harvestExists", "qualityExists"}) {
            String query = sql(TracePhotoMapper.class, method);
            assertTrue(query.contains("id = ? AND batch_id = ?"));
        }
    }

    @Test
    void publicListAndImageRequireOptInAndManagedFile() {
        for (String method : new String[]{"listPublic", "findPublicKey"}) {
            String query = sql(TracePhotoMapper.class, method);
            assertTrue(query.contains("batch_id = ?"));
            assertTrue(query.contains("public_visible = 1"));
            assertTrue(query.contains("LEFT(file_url, 13) = 'TRACE_PHOTOS/'"));
        }
        String publicList = sql(TracePhotoMapper.class, "listPublic");
        assertTrue(publicList.startsWith("SELECT id, related_type"));
        assertFalse(publicList.contains("uploaded_by"));
        assertFalse(publicList.contains("file_name"));
        String published = sql(PublicTraceMapper.class, "findPublished");
        assertTrue(published.contains("t.status = 'PUBLISHED'"));
        assertTrue(published.contains("u.role_code = 'FARMER' AND u.status = 1"));
    }

    private String sql(Class<?> mapper, String method) {
        return configuration.getMappedStatement(mapper.getName() + "." + method)
                .getBoundSql(Map.of("farmerId", 11L, "batchId", 27L, "id", 2L, "recordId", 5L,
                        "traceCode", "DEMO-TRACE")).getSql().trim();
    }
}
