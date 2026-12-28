package com.agritrace.backend.service;

import com.agritrace.backend.dao.AdminProductCategoryMapper;
import com.agritrace.backend.dto.admin.AdminProductCategoryForm;
import com.agritrace.backend.service.impl.AdminProductCategoryServiceImpl;
import com.agritrace.backend.vo.admin.AdminProductCategoryRow;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import static org.junit.jupiter.api.Assertions.*;

class AdminProductCategoryServiceTest {
    private static class Mapper implements AdminProductCategoryMapper {
        String name;
        int order;
        boolean duplicate;
        int writes;
        @Override public List<AdminProductCategoryRow> list() {
            return List.of(new AdminProductCategoryRow(3L,"谷物类",50,1,2L));
        }
        @Override public int create(String name,int sortOrder) {
            writes++;
            if (duplicate) throw new DuplicateKeyException("database details");
            this.name=name; order=sortOrder;
            return 1;
        }
    }
    private final Mapper mapper=new Mapper();
    private final AdminProductCategoryService service=new AdminProductCategoryServiceImpl(mapper);

    @Test void listPreservesDatabaseValues() {
        assertEquals(2L, service.list().get(0).productCount());
        assertEquals("谷物类", service.list().get(0).categoryName());
    }

    @Test void createTrimsNameAndUsesValidatedOrder() {
        service.create(new AdminProductCategoryForm("  食用菌类  ",240));
        assertEquals("食用菌类",mapper.name);
        assertEquals(240,mapper.order);
        assertEquals(1,mapper.writes);
    }

    @Test void rejectsInvalidFieldsBeforeWriting() {
        for (var form : List.of(new AdminProductCategoryForm("",5),
                new AdminProductCategoryForm("【演示】旧分类",1),
                new AdminProductCategoryForm("含\n控制字符",5),
                new AdminProductCategoryForm("长".repeat(61),5),
                new AdminProductCategoryForm("谷物类",-1),
                new AdminProductCategoryForm("谷物类",10000),
                new AdminProductCategoryForm("谷物类",null))) {
            assertEquals(400,assertThrows(AdminProductCategoryProblem.class,()->service.create(form)).getStatus());
        }
        assertEquals(400,assertThrows(AdminProductCategoryProblem.class,()->service.create(null)).getStatus());
        assertEquals(0,mapper.writes);
    }

    @Test void duplicateIsConflictWithoutDatabaseDetails() {
        mapper.duplicate=true;
        var error=assertThrows(AdminProductCategoryProblem.class,()->service.create(new AdminProductCategoryForm("谷物类",50)));
        assertEquals(409,error.getStatus());
        assertEquals("该分类名称已存在，请勿重复创建",error.getMessage());
    }
}
