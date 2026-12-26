package com.agritrace.backend.dao;

import com.agritrace.backend.dto.farmer.PublishedLogisticsForm;
import com.agritrace.backend.vo.farmer.PublishedLogisticsRow;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PublishedLogisticsMapper {
    String RECORDS = """
            SELECT l.id, l.event_type, l.event_at, l.public_city, l.detail_place,
                   l.logistics_no, l.remark, l.created_by, u.display_name AS recorder_name, l.created_at
            FROM published_logistics_event l
            JOIN trace_batch t ON t.id = l.batch_id
            JOIN sys_user u ON u.id = l.created_by
            WHERE t.id = #{batchId} AND t.owner_id = #{farmerId} AND t.status = 'PUBLISHED'
            """;

    @Select(RECORDS + " ORDER BY l.event_at DESC, l.id DESC LIMIT 201")
    @Results(id = "publishedLogisticsRow", value = {
        @Result(id = true, column = "id", property = "id"),
        @Result(column = "event_type", property = "eventType"),
        @Result(column = "event_at", property = "eventAt"),
        @Result(column = "public_city", property = "publicCity"),
        @Result(column = "detail_place", property = "detailPlace"),
        @Result(column = "logistics_no", property = "logisticsNo"),
        @Result(column = "remark", property = "remark"),
        @Result(column = "created_by", property = "createdBy"),
        @Result(column = "recorder_name", property = "recorderName"),
        @Result(column = "created_at", property = "createdAt")
    })
    List<PublishedLogisticsRow> list(@Param("farmerId") Long farmerId, @Param("batchId") Long batchId);

    @Select(RECORDS + " AND l.request_key = #{requestKey} FOR UPDATE")
    @ResultMap("publishedLogisticsRow")
    PublishedLogisticsRow findByRequestKey(@Param("farmerId") Long farmerId,
            @Param("batchId") Long batchId, @Param("requestKey") String requestKey);

    @Insert("""
            INSERT INTO published_logistics_event
                (batch_id, event_type, event_at, public_city, detail_place,
                 logistics_no, remark, created_by, request_key)
            SELECT t.id, #{form.eventType}, #{form.eventAt}, #{form.publicCity}, #{form.detailPlace},
                   #{form.logisticsNo}, #{form.remark}, u.id, #{form.requestKey}
            FROM trace_batch t JOIN sys_user u ON u.id = t.owner_id
            WHERE t.id = #{batchId} AND t.owner_id = #{farmerId} AND t.status = 'PUBLISHED'
              AND u.role_code = 'FARMER' AND u.status = 1
            """)
    int append(@Param("farmerId") Long farmerId, @Param("batchId") Long batchId,
               @Param("form") PublishedLogisticsForm form);
}
