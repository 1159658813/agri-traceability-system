package com.agritrace.backend.dao;

import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PublishedLogisticsMapperTest {
    @Test
    void mapperRegistrationAndSqlKeepPublicAndPrivateBoundaries() {
        Configuration configuration = new Configuration();
        configuration.addMapper(PublishedLogisticsMapper.class);
        configuration.addMapper(PublicTraceMapper.class);

        String prefix = PublishedLogisticsMapper.class.getName();
        var parameters = Map.of("farmerId", 11L, "batchId", 27L, "requestKey", "key");
        String list = configuration.getMappedStatement(prefix + ".list").getBoundSql(parameters).getSql();
        assertTrue(list.contains("t.owner_id = ?"));
        assertTrue(list.contains("t.status = 'PUBLISHED'"));
        String lookup = configuration.getMappedStatement(prefix + ".findByRequestKey").getBoundSql(parameters).getSql();
        assertTrue(lookup.contains("l.request_key = ?"));
        assertTrue(lookup.contains("FOR UPDATE"));

        String publicSql = configuration.getMappedStatement(PublicTraceMapper.class.getName() + ".recentLogistics")
                .getBoundSql(Map.of("batchId", 27L)).getSql();
        assertTrue(publicSql.contains("l.public_city"));
        assertTrue(publicSql.contains("t.status = 'PUBLISHED'"));
        for (String column : new String[]{"detail_place", "logistics_no", "created_by", "remark", "request_key"}) {
            assertFalse(publicSql.contains(column), column);
        }
    }
}
