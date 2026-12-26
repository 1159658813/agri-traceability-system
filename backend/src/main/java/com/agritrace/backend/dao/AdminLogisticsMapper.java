package com.agritrace.backend.dao;

import com.agritrace.backend.dto.admin.AdminLogisticsQuery;
import com.agritrace.backend.vo.admin.AdminLogisticsRow;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AdminLogisticsMapper {
    String FILTERED_RECORDS = """
            FROM published_logistics_event l
            JOIN trace_batch t ON t.id = l.batch_id
            JOIN agri_product p ON p.id = t.product_id
            JOIN planting_base b ON b.id = t.base_id
            JOIN sys_user owner_account ON owner_account.id = t.owner_id
            JOIN sys_user recorder ON recorder.id = l.created_by
            WHERE t.status = 'PUBLISHED'
            <if test="query.batchId != null">
                AND t.id = #{query.batchId}
            </if>
            <if test="query.keyword != null">
                AND (LOCATE(#{query.keyword}, t.batch_no) &gt; 0
                  OR LOCATE(#{query.keyword}, t.trace_code) &gt; 0
                  OR LOCATE(#{query.keyword}, p.product_name) &gt; 0)
            </if>
            <if test="query.farmer != null">
                AND (LOCATE(#{query.farmer}, owner_account.username) &gt; 0
                  OR LOCATE(#{query.farmer}, owner_account.display_name) &gt; 0)
            </if>
            <if test="query.eventType != null">
                AND l.event_type = #{query.eventType}
            </if>
            <if test="query.fromAt != null">
                AND l.event_at &gt;= #{query.fromAt}
            </if>
            <if test="query.toAt != null">
                AND l.event_at &lt;= #{query.toAt}
            </if>
            """;

    @Select("<script> SELECT COUNT(*) " + FILTERED_RECORDS + "</script>")
    long count(@Param("query") AdminLogisticsQuery query);

    @Select("""
            <script>
            SELECT l.id, t.id AS batch_id, t.batch_no, t.trace_code, p.product_name, b.base_name,
                   CONCAT_WS(' · ', NULLIF(TRIM(b.province), ''), NULLIF(TRIM(b.city), ''),
                             NULLIF(TRIM(b.district), '')) AS origin_region,
                   t.owner_id, owner_account.username AS owner_username,
                   owner_account.display_name AS owner_name,
                   l.event_type, l.event_at, l.public_city, l.detail_place, l.logistics_no, l.remark,
                   l.created_by, recorder.username AS recorder_username,
                   recorder.display_name AS recorder_name, l.created_at
            """ + FILTERED_RECORDS + """
            ORDER BY l.created_at DESC, l.id DESC
            LIMIT #{pageSize} OFFSET #{offset}
            </script>
            """)
    @ConstructorArgs({
        @Arg(column = "id", javaType = Long.class),
        @Arg(column = "batch_id", javaType = Long.class),
        @Arg(column = "batch_no", javaType = String.class),
        @Arg(column = "trace_code", javaType = String.class),
        @Arg(column = "product_name", javaType = String.class),
        @Arg(column = "base_name", javaType = String.class),
        @Arg(column = "origin_region", javaType = String.class),
        @Arg(column = "owner_id", javaType = Long.class),
        @Arg(column = "owner_username", javaType = String.class),
        @Arg(column = "owner_name", javaType = String.class),
        @Arg(column = "event_type", javaType = String.class),
        @Arg(column = "event_at", javaType = LocalDateTime.class),
        @Arg(column = "public_city", javaType = String.class),
        @Arg(column = "detail_place", javaType = String.class),
        @Arg(column = "logistics_no", javaType = String.class),
        @Arg(column = "remark", javaType = String.class),
        @Arg(column = "created_by", javaType = Long.class),
        @Arg(column = "recorder_username", javaType = String.class),
        @Arg(column = "recorder_name", javaType = String.class),
        @Arg(column = "created_at", javaType = LocalDateTime.class)
    })
    List<AdminLogisticsRow> list(@Param("query") AdminLogisticsQuery query,
                                 @Param("pageSize") int pageSize, @Param("offset") long offset);
}
