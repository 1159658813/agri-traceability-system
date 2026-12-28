package com.agritrace.backend.dao;

import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AdminArchiveMapperTest {
    @Test
    void eachKindUsesOnlyItsFixedTableAndBoundFilters() {
        Configuration config = new Configuration();
        config.addMapper(AdminArchiveMapper.class);
        String key = AdminArchiveMapper.class.getName();
        Map<String,String> tables = Map.of("PRODUCT","agri_product p","BATCH","trace_batch b",
                "FARM","farm_record r","HARVEST","harvest_record r","QUALITY","quality_inspection r","CIRCULATION","circulation_record r");
        for (var entry : tables.entrySet()) {
            var args = Map.of("kind",entry.getKey(),"keyword","%_unsafe'","status","","offset",0L,"size",10);
            String list = config.getMappedStatement(key + ".list").getBoundSql(args).getSql();
            String count = config.getMappedStatement(key + ".count").getBoundSql(args).getSql();
            assertTrue(list.contains("FROM " + entry.getValue()), list);
            assertTrue(count.contains("FROM " + entry.getValue()));
            assertTrue(list.contains("LIMIT ? OFFSET ?"));
            assertTrue(list.contains("LOCATE(?,"));
            assertFalse(list.contains("%_unsafe"));
            assertFalse(list.contains("password_hash"));
        }
    }

    @Test
    void unknownKindNeverInterpolatesTableNames() {
        Configuration config = new Configuration();
        config.addMapper(AdminArchiveMapper.class);
        String sql = config.getMappedStatement(AdminArchiveMapper.class.getName() + ".count")
                .getBoundSql(Map.of("kind","bad-table","keyword","","status","")).getSql();
        assertTrue(sql.contains("WHERE 1 = 0"));
        assertFalse(sql.contains("bad-table"));
    }
}
