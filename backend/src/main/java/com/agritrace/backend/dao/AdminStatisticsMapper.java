package com.agritrace.backend.dao;

import com.agritrace.backend.vo.admin.AdminStatisticsCounts;
import com.agritrace.backend.vo.admin.AdminStatisticsItem;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AdminStatisticsMapper {
    @Select("""
            SELECT
              (SELECT COUNT(*) FROM sys_user WHERE role_code = 'FARMER') AS farmer_count,
              (SELECT COUNT(*) FROM sys_user WHERE role_code = 'FARMER' AND status = 1) AS active_farmer_count,
              (SELECT COUNT(*) FROM planting_base) AS base_count,
              (SELECT COUNT(*) FROM planting_base WHERE status = 1) AS active_base_count,
              (SELECT COUNT(*) FROM agri_product) AS product_count,
              (SELECT COUNT(*) FROM agri_product WHERE status = 1) AS active_product_count,
              COUNT(*) AS batch_count,
              COUNT(CASE WHEN status = 'DRAFT' THEN 1 END) AS draft_count,
              COUNT(CASE WHEN status = 'SUBMITTED' THEN 1 END) AS submitted_count,
              COUNT(CASE WHEN status = 'REJECTED' THEN 1 END) AS rejected_count,
              COUNT(CASE WHEN status = 'PUBLISHED' THEN 1 END) AS published_count,
              (SELECT COUNT(*) FROM farmer_application WHERE review_status = 'PENDING') AS pending_application_count
            FROM trace_batch
            """)
    @ConstructorArgs({
            @Arg(column = "farmer_count", javaType = long.class),
            @Arg(column = "active_farmer_count", javaType = long.class),
            @Arg(column = "base_count", javaType = long.class),
            @Arg(column = "active_base_count", javaType = long.class),
            @Arg(column = "product_count", javaType = long.class),
            @Arg(column = "active_product_count", javaType = long.class),
            @Arg(column = "batch_count", javaType = long.class),
            @Arg(column = "draft_count", javaType = long.class),
            @Arg(column = "submitted_count", javaType = long.class),
            @Arg(column = "rejected_count", javaType = long.class),
            @Arg(column = "published_count", javaType = long.class),
            @Arg(column = "pending_application_count", javaType = long.class)
    })
    AdminStatisticsCounts countOverview();

    // 产品档案数量，而不是批次数；保留停用分类下的历史档案。
    @Select("""
            SELECT c.category_name AS name, COUNT(*) AS value
            FROM agri_product p
            JOIN product_category c ON c.id = p.category_id
            GROUP BY c.id, c.category_name
            ORDER BY value DESC, c.id ASC
            """)
    @ConstructorArgs({
            @Arg(column = "name", javaType = String.class),
            @Arg(column = "value", javaType = long.class)
    })
    List<AdminStatisticsItem> countCategories();

    @Select("""
            SELECT DATE_FORMAT(published_at, '%Y-%m') AS name, COUNT(*) AS value
            FROM trace_batch
            WHERE status = 'PUBLISHED' AND published_at >= #{start} AND published_at < #{end}
            GROUP BY DATE_FORMAT(published_at, '%Y-%m')
            ORDER BY name
            """)
    @ConstructorArgs({
            @Arg(column = "name", javaType = String.class),
            @Arg(column = "value", javaType = long.class)
    })
    List<AdminStatisticsItem> countPublishedByMonth(@Param("start") LocalDateTime start,
                                                    @Param("end") LocalDateTime end);

    // 与管理员物流监管统一口径，不混入发布前流通记录。
    @Select("""
            SELECT l.event_type AS name, COUNT(*) AS value
            FROM published_logistics_event l
            JOIN trace_batch t ON t.id = l.batch_id
            WHERE t.status = 'PUBLISHED'
            GROUP BY l.event_type
            ORDER BY value DESC, l.event_type ASC
            """)
    @ConstructorArgs({
            @Arg(column = "name", javaType = String.class),
            @Arg(column = "value", javaType = long.class)
    })
    List<AdminStatisticsItem> countLogisticsTypes();
}
