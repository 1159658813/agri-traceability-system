package com.agritrace.backend.dao;

import com.agritrace.backend.dto.admin.AdminNoticeForm;
import com.agritrace.backend.vo.admin.AdminNoticeRow;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
public interface AdminNoticeMapper {
    String FILTER = """
        FROM sys_notice n
        WHERE (#{status} = '' OR n.status = #{status})
          AND (#{type} = '' OR n.notice_type = #{type})
          AND (#{keyword} = '' OR LOCATE(#{keyword}, n.title) > 0)
        """;

    @Select("SELECT COUNT(*) " + FILTER)
    long count(@Param("status") String status, @Param("type") String type, @Param("keyword") String keyword);

    @Select("""
        SELECT n.id, n.title, n.content, n.notice_type, n.status, n.is_top,
               n.published_at, n.expires_at, n.created_at, n.updated_at, n.created_by, n.updated_by,
               CASE
                 WHEN n.status <> 'PUBLISHED' THEN 'HIDDEN'
                 WHEN n.expires_at IS NOT NULL AND n.expires_at <= NOW() THEN 'EXPIRED'
                 WHEN n.published_at IS NULL OR n.published_at > NOW() THEN 'SCHEDULED'
                 ELSE 'VISIBLE'
               END AS visibility
        """ + FILTER + " ORDER BY n.updated_at DESC, n.id DESC LIMIT #{size} OFFSET #{offset}")
    @ConstructorArgs({
        @Arg(column="id", javaType=Long.class),
        @Arg(column="title", javaType=String.class),
        @Arg(column="content", javaType=String.class),
        @Arg(column="notice_type", javaType=String.class),
        @Arg(column="status", javaType=String.class),
        @Arg(column="is_top", javaType=boolean.class),
        @Arg(column="published_at", javaType=LocalDateTime.class),
        @Arg(column="expires_at", javaType=LocalDateTime.class),
        @Arg(column="created_at", javaType=LocalDateTime.class),
        @Arg(column="updated_at", javaType=LocalDateTime.class),
        @Arg(column="created_by", javaType=Long.class),
        @Arg(column="updated_by", javaType=Long.class),
        @Arg(column="visibility", javaType=String.class)
    })
    List<AdminNoticeRow> list(@Param("status") String status, @Param("type") String type,
                             @Param("keyword") String keyword, @Param("size") int size, @Param("offset") long offset);

    @Select("SELECT status FROM sys_notice WHERE id = #{id} FOR UPDATE")
    String lockStatus(@Param("id") long id);

    @Insert("""
        INSERT INTO sys_notice(title, content, notice_type, status, is_top, expires_at, created_by, updated_by)
        VALUES(#{form.title}, #{form.content}, #{form.noticeType}, 'DRAFT', #{form.top},
               #{form.expiresAt,jdbcType=TIMESTAMP}, #{adminId}, #{adminId})
        """)
    int insertDraft(@Param("form") AdminNoticeForm form, @Param("adminId") long adminId);

    @Update("""
        UPDATE sys_notice SET title=#{form.title}, content=#{form.content}, notice_type=#{form.noticeType},
           is_top=#{form.top}, expires_at=#{form.expiresAt,jdbcType=TIMESTAMP},
           updated_by=#{adminId}, updated_at=NOW()
        WHERE id=#{id} AND status IN ('DRAFT','WITHDRAWN')
        """)
    int updateDraft(@Param("id") long id, @Param("form") AdminNoticeForm form, @Param("adminId") long adminId);

    @Update("""
        UPDATE sys_notice SET status='PUBLISHED', published_at=CASE WHEN published_at IS NULL OR published_at > NOW() THEN NOW() ELSE published_at END,
           updated_by=#{adminId}, updated_at=NOW()
        WHERE id=#{id} AND status IN ('DRAFT','WITHDRAWN')
          AND CHAR_LENGTH(TRIM(title)) BETWEEN 1 AND 150
          AND CHAR_LENGTH(TRIM(content)) BETWEEN 1 AND 10000
          AND (expires_at IS NULL OR expires_at > NOW())
        """)
    int publish(@Param("id") long id, @Param("adminId") long adminId);

    @Update("""
        UPDATE sys_notice SET status='WITHDRAWN', updated_by=#{adminId}, updated_at=NOW()
        WHERE id=#{id} AND status='PUBLISHED'
        """)
    int withdraw(@Param("id") long id, @Param("adminId") long adminId);
}
