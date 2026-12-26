package com.agritrace.backend.dao;

import com.agritrace.backend.vo.attachment.BatchPhoto;
import com.agritrace.backend.vo.attachment.PublicPhoto;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface TracePhotoMapper {
    String OWNED_BATCH = """
            SELECT t.status FROM trace_batch t
            JOIN agri_product p ON p.id = t.product_id AND p.owner_id = t.owner_id
            JOIN planting_base b ON b.id = t.base_id AND b.owner_id = t.owner_id
            WHERE t.id = #{batchId} AND t.owner_id = #{farmerId}
            """;
    String MANAGED = """
            FROM trace_attachment
            WHERE batch_id = #{batchId}
              AND file_type = 'image/jpeg' AND LEFT(file_url, 13) = 'TRACE_PHOTOS/'
              AND related_type IN ('BATCH', 'FARM', 'HARVEST', 'QUALITY')
            """;

    @Select(OWNED_BATCH)
    String ownedStatus(@Param("farmerId") Long farmerId, @Param("batchId") Long batchId);

    @Select(OWNED_BATCH + " FOR UPDATE")
    String lockOwnedStatus(@Param("farmerId") Long farmerId, @Param("batchId") Long batchId);

    @Select("SELECT COUNT(*) FROM trace_batch WHERE id = #{batchId}")
    int batchExists(@Param("batchId") Long batchId);

    @Select("SELECT COUNT(*) FROM farm_record WHERE id = #{recordId} AND batch_id = #{batchId}")
    int farmExists(@Param("batchId") Long batchId, @Param("recordId") Long recordId);

    @Select("SELECT COUNT(*) FROM harvest_record WHERE id = #{recordId} AND batch_id = #{batchId}")
    int harvestExists(@Param("batchId") Long batchId, @Param("recordId") Long recordId);

    @Select("SELECT COUNT(*) FROM quality_inspection WHERE id = #{recordId} AND batch_id = #{batchId}")
    int qualityExists(@Param("batchId") Long batchId, @Param("recordId") Long recordId);

    @Select("SELECT COUNT(*) " + MANAGED)
    int count(@Param("batchId") Long batchId);

    @Select("SELECT id, related_type, related_id, public_visible, created_at " +
            MANAGED + " ORDER BY created_at DESC, id DESC LIMIT 20")
    @ConstructorArgs({
        @Arg(column = "id", javaType = Long.class),
        @Arg(column = "related_type", javaType = String.class),
        @Arg(column = "related_id", javaType = Long.class),
        @Arg(column = "public_visible", javaType = boolean.class),
        @Arg(column = "created_at", javaType = LocalDateTime.class)
    })
    List<BatchPhoto> list(@Param("batchId") Long batchId);

    @Select("SELECT id, related_type " + MANAGED +
            " AND public_visible = 1 ORDER BY created_at ASC, id ASC LIMIT 20")
    @ConstructorArgs({
        @Arg(column = "id", javaType = Long.class),
        @Arg(column = "related_type", javaType = String.class)
    })
    List<PublicPhoto> listPublic(@Param("batchId") Long batchId);

    @Select("SELECT file_url " + MANAGED + " AND id = #{id}")
    String findKey(@Param("batchId") Long batchId, @Param("id") Long id);

    @Select("SELECT file_url " + MANAGED + " AND id = #{id} AND public_visible = 1")
    String findPublicKey(@Param("batchId") Long batchId, @Param("id") Long id);

    @Insert("""
            INSERT INTO trace_attachment
                (batch_id, related_type, related_id, file_name, file_url,
                 file_type, public_visible, uploaded_by)
            VALUES (#{batchId}, #{relatedType}, #{relatedId}, 'trace-photo.jpg', #{key},
                    'image/jpeg', #{publicVisible}, #{farmerId})
            """)
    int insert(@Param("batchId") Long batchId, @Param("relatedType") String relatedType,
               @Param("relatedId") Long relatedId, @Param("key") String key,
               @Param("publicVisible") boolean publicVisible, @Param("farmerId") Long farmerId);

    @Delete("DELETE " + MANAGED + " AND id = #{id}")
    int delete(@Param("batchId") Long batchId, @Param("id") Long id);
}
