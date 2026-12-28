package com.agritrace.backend.dao;

import com.agritrace.backend.vo.admin.AdminArchiveRow;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface AdminArchiveMapper {
    // 固定分支选择，不将调用者传入的类型拼成表名。
    String BATCH_JOIN = """
            JOIN trace_batch b ON b.id = r.batch_id
            JOIN agri_product p ON p.id = b.product_id
            JOIN planting_base pb ON pb.id = b.base_id
            JOIN sys_user u ON u.id = b.owner_id
            """;

    String RECORD_PREFIX = """
            SELECT r.id, b.batch_no, p.product_name, pb.base_name,
                   u.display_name AS farmer_name,
            """;

    String SOURCE = """
            FROM (
            <choose>
              <when test="kind == 'PRODUCT'">
                SELECT p.id, NULL AS batch_no, p.product_name, NULL AS base_name,
                       u.display_name AS farmer_name, c.category_name AS subject,
                       CASE WHEN p.status = 1 THEN 'ENABLED' ELSE 'DISABLED' END AS status,
                       p.created_at AS event_at, p.variety AS detail
                FROM agri_product p JOIN product_category c ON c.id = p.category_id
                JOIN sys_user u ON u.id = p.owner_id
              </when>
              <when test="kind == 'BATCH'">
                SELECT b.id, b.batch_no, p.product_name, pb.base_name,
                       u.display_name AS farmer_name, b.trace_code AS subject,
                       b.status, b.created_at AS event_at, b.remark AS detail
                FROM trace_batch b JOIN agri_product p ON p.id = b.product_id
                JOIN planting_base pb ON pb.id = b.base_id
                JOIN sys_user u ON u.id = b.owner_id
              </when>
              <when test="kind == 'FARM'">
            """ + RECORD_PREFIX + """
                r.operation_type AS subject, b.status, r.operated_at AS event_at,
                r.description AS detail FROM farm_record r
            """ + BATCH_JOIN + """
              </when>
              <when test="kind == 'HARVEST'">
            """ + RECORD_PREFIX + """
                CONCAT(r.quantity_kg, ' kg') AS subject, b.status, r.harvested_at AS event_at,
                CONCAT_WS(' · ', NULLIF(r.grade, ''), NULLIF(r.remark, '')) AS detail
                FROM harvest_record r
            """ + BATCH_JOIN + """
              </when>
              <when test="kind == 'QUALITY'">
            """ + RECORD_PREFIX + """
                r.inspection_item AS subject, r.conclusion AS status, r.inspected_at AS event_at,
                CONCAT_WS(' · ', NULLIF(r.inspection_org, ''), NULLIF(r.report_no, ''), NULLIF(r.remark, '')) AS detail
                FROM quality_inspection r
            """ + BATCH_JOIN + """
              </when>
              <when test="kind == 'CIRCULATION'">
            """ + RECORD_PREFIX + """
                r.event_type AS subject, b.status, r.event_at,
                CONCAT_WS(' · ', NULLIF(r.from_place, ''), NULLIF(r.to_place, ''), NULLIF(r.remark, '')) AS detail
                FROM circulation_record r
            """ + BATCH_JOIN + """
              </when>
              <otherwise>
                SELECT 0 AS id, NULL AS batch_no, NULL AS product_name, NULL AS base_name,
                       NULL AS farmer_name, NULL AS subject, NULL AS status, NULL AS event_at, NULL AS detail
                WHERE 1 = 0
              </otherwise>
            </choose>
            ) a
            WHERE (#{keyword} = '' OR LOCATE(#{keyword}, COALESCE(a.batch_no, '')) &gt; 0
                OR LOCATE(#{keyword}, COALESCE(a.product_name, '')) &gt; 0
                OR LOCATE(#{keyword}, COALESCE(a.base_name, '')) &gt; 0
                OR LOCATE(#{keyword}, COALESCE(a.farmer_name, '')) &gt; 0
                OR LOCATE(#{keyword}, COALESCE(a.subject, '')) &gt; 0)
            AND (#{status} = '' OR a.status = #{status})
            """;

    @Select("<script> SELECT COUNT(*) " + SOURCE + " </script>")
    long count(@Param("kind") String kind, @Param("keyword") String keyword, @Param("status") String status);

    @Select("<script> SELECT a.id, a.batch_no, a.product_name, a.base_name, a.farmer_name, a.subject, a.status, a.event_at, a.detail "
            + SOURCE + " ORDER BY a.event_at DESC, a.id DESC LIMIT #{size} OFFSET #{offset} </script>")
    @ConstructorArgs({
            @Arg(column = "id", javaType = long.class),
            @Arg(column = "batch_no", javaType = String.class),
            @Arg(column = "product_name", javaType = String.class),
            @Arg(column = "base_name", javaType = String.class),
            @Arg(column = "farmer_name", javaType = String.class),
            @Arg(column = "subject", javaType = String.class),
            @Arg(column = "status", javaType = String.class),
            @Arg(column = "event_at", javaType = LocalDateTime.class),
            @Arg(column = "detail", javaType = String.class)
    })
    List<AdminArchiveRow> list(@Param("kind") String kind, @Param("keyword") String keyword,
                              @Param("status") String status, @Param("size") int size, @Param("offset") long offset);
}
