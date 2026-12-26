package com.agritrace.backend.dao;

import com.agritrace.backend.vo.farmer.FarmerBatchSummary;
import com.agritrace.backend.vo.farmer.FarmerBatchCounts;
import com.agritrace.backend.vo.farmer.FarmerRecentLogistics;
import java.util.List;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface FarmerWorkspaceMapper {
    @Select("SELECT COUNT(*) FROM planting_base WHERE owner_id = #{ownerId}")
    int countBases(@Param("ownerId") Long ownerId);

    @Select("SELECT COUNT(*) FROM agri_product WHERE owner_id = #{ownerId}")
    int countProducts(@Param("ownerId") Long ownerId);

    @Select("""
            SELECT COUNT(*) AS total,
                   COUNT(CASE WHEN t.status = 'DRAFT' THEN 1 END) AS draft,
                   COUNT(CASE WHEN t.status = 'SUBMITTED' THEN 1 END) AS pending,
                   COUNT(CASE WHEN t.status = 'REJECTED' THEN 1 END) AS rejected,
                   COUNT(CASE WHEN t.status = 'PUBLISHED' THEN 1 END) AS published
            FROM trace_batch t
            JOIN agri_product p ON p.id = t.product_id AND p.owner_id = #{ownerId}
            JOIN planting_base b ON b.id = t.base_id AND b.owner_id = #{ownerId}
            WHERE t.owner_id = #{ownerId}
            """)
    @ConstructorArgs({
            @Arg(column = "total", javaType = int.class),
            @Arg(column = "draft", javaType = int.class),
            @Arg(column = "pending", javaType = int.class),
            @Arg(column = "rejected", javaType = int.class),
            @Arg(column = "published", javaType = int.class)
    })
    FarmerBatchCounts countStatuses(@Param("ownerId") Long ownerId);

    @Select("""
            SELECT t.id, t.batch_no, p.product_name, b.base_name, t.status, t.created_at, t.updated_at
            FROM trace_batch t
            JOIN agri_product p ON p.id = t.product_id AND p.owner_id = #{ownerId}
            JOIN planting_base b ON b.id = t.base_id AND b.owner_id = #{ownerId}
            WHERE t.owner_id = #{ownerId}
            ORDER BY t.updated_at DESC, t.id DESC
            LIMIT 10
            """)
    @Results({
            @Result(column = "id", property = "id", id = true),
            @Result(column = "batch_no", property = "batchNo"),
            @Result(column = "product_name", property = "productName"),
            @Result(column = "base_name", property = "baseName"),
            @Result(column = "status", property = "status"),
            @Result(column = "created_at", property = "createdAt"),
            @Result(column = "updated_at", property = "updatedAt")
    })
    List<FarmerBatchSummary> recentBatches(@Param("ownerId") Long ownerId);

    @Select("""
            SELECT l.id, t.id AS batch_id, t.batch_no, p.product_name,
                   l.event_type, l.event_at, l.public_city, l.created_at
            FROM published_logistics_event l
            JOIN trace_batch t ON t.id = l.batch_id
            JOIN agri_product p ON p.id = t.product_id AND p.owner_id = #{ownerId}
            JOIN planting_base b ON b.id = t.base_id AND b.owner_id = #{ownerId}
            WHERE t.owner_id = #{ownerId} AND t.status = 'PUBLISHED'
            ORDER BY l.created_at DESC, l.id DESC
            LIMIT 5
            """)
    @Results({
            @Result(column = "id", property = "id", id = true),
            @Result(column = "batch_id", property = "batchId"),
            @Result(column = "batch_no", property = "batchNo"),
            @Result(column = "product_name", property = "productName"),
            @Result(column = "event_type", property = "eventType"),
            @Result(column = "event_at", property = "eventAt"),
            @Result(column = "public_city", property = "publicCity"),
            @Result(column = "created_at", property = "recordedAt")
    })
    List<FarmerRecentLogistics> recentLogistics(@Param("ownerId") Long ownerId);
}
