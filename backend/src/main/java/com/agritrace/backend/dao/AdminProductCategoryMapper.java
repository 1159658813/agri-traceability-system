package com.agritrace.backend.dao;

import com.agritrace.backend.vo.admin.AdminProductCategoryRow;
import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface AdminProductCategoryMapper {
    @Select("""
            SELECT c.id, c.category_name, c.sort_order, c.status, COUNT(p.id) AS product_count
            FROM product_category c
            LEFT JOIN agri_product p ON p.category_id = c.id
            GROUP BY c.id, c.category_name, c.sort_order, c.status
            ORDER BY c.sort_order, c.id
            """)
    @ConstructorArgs({
        @Arg(column="id", javaType=Long.class, id=true),
        @Arg(column="category_name", javaType=String.class),
        @Arg(column="sort_order", javaType=int.class),
        @Arg(column="status", javaType=int.class),
        @Arg(column="product_count", javaType=long.class)
    })
    List<AdminProductCategoryRow> list();

    @Insert("""
            INSERT INTO product_category (category_name, sort_order, status)
            VALUES (#{name}, #{sortOrder}, 1)
            """)
    int create(@Param("name") String name, @Param("sortOrder") int sortOrder);
}
