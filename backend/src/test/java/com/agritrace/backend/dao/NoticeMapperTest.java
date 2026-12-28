package com.agritrace.backend.dao;

import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NoticeMapperTest {
    private final Configuration config=new Configuration();
    NoticeMapperTest() {
        config.addMapper(PublicNoticeMapper.class);
        config.addMapper(AdminNoticeMapper.class);
    }

    @Test void everyPublicReadUsesSameVisibilityPredicateAndWhitelist() {
        for(String method : new String[]{"selectVisible","selectVisibleById","countVisible","selectVisiblePage"}) {
            String sql=sql(PublicNoticeMapper.class,method);
            assertTrue(sql.contains("status = 'PUBLISHED'"));
            assertTrue(sql.contains("published_at <= NOW()"));
            assertTrue(sql.contains("expires_at IS NULL OR expires_at > NOW()"));
            assertFalse(sql.contains("created_by"));
            assertFalse(sql.contains("updated_by"));
        }
        assertTrue(sql(PublicNoticeMapper.class,"selectVisiblePage").contains("ORDER BY is_top DESC, published_at DESC, id DESC LIMIT ? OFFSET ?"));
    }

    @Test void writeSqlPreservesLifecycleAndAttribution() {
        assertTrue(sql(AdminNoticeMapper.class,"lockStatus").endsWith("FOR UPDATE"));
        assertTrue(sql(AdminNoticeMapper.class,"insertDraft").contains("'DRAFT'"));
        assertTrue(sql(AdminNoticeMapper.class,"updateDraft").contains("status IN ('DRAFT','WITHDRAWN')"));
        assertTrue(sql(AdminNoticeMapper.class,"publish").contains("expires_at IS NULL OR expires_at > NOW()"));
        assertTrue(sql(AdminNoticeMapper.class,"publish").contains("CHAR_LENGTH(TRIM(content)) BETWEEN 1 AND 10000"));
        assertTrue(sql(AdminNoticeMapper.class,"publish").contains("status IN ('DRAFT','WITHDRAWN')"));
        assertTrue(sql(AdminNoticeMapper.class,"withdraw").contains("status='PUBLISHED'"));
        assertTrue(sql(AdminNoticeMapper.class,"list").contains("LOCATE(?, n.title)"));
    }

    private String sql(Class<?> mapper,String method) {
        return config.getMappedStatement(mapper.getName()+"."+method).getBoundSql(Map.of())
                .getSql().replaceAll("\\s+"," ").trim();
    }
}
