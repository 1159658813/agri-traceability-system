package com.agritrace.backend.dao;

import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AdminProductCategoryMapperTest {
    @Test void mapperRegistersAndBindsParameters(){
        var config=new Configuration();
        config.addMapper(AdminProductCategoryMapper.class);
        String prefix=AdminProductCategoryMapper.class.getName()+".";
        var list=config.getMappedStatement(prefix+"list");
        assertTrue(list.getBoundSql(null).getSql().contains("LEFT JOIN agri_product"));
        assertEquals(5,list.getResultMaps().get(0).getConstructorResultMappings().size());
        var save=config.getMappedStatement(prefix+"create").getBoundSql(Map.of("name","谷物类","sortOrder",50));
        assertTrue(save.getSql().contains("VALUES (?, ?, 1)"));
        assertEquals("name",save.getParameterMappings().get(0).getProperty());
        assertEquals("sortOrder",save.getParameterMappings().get(1).getProperty());
    }
}
