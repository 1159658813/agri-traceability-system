package com.agritrace.backend.dao;
import org.apache.ibatis.annotations.ResultMap;
import com.agritrace.backend.dto.portal.PublicNotice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Result;

import java.util.List;

@Mapper
public interface PublicNoticeMapper {
    String VISIBLE = """
        status = 'PUBLISHED'
        AND published_at <= NOW()
        AND (expires_at IS NULL OR expires_at > NOW())
        """;
    String FIELDS = "SELECT id, title, content, notice_type, is_top, published_at FROM sys_notice WHERE ";
    String ORDER = " ORDER BY is_top DESC, published_at DESC, id DESC";

    @Results(id = "publicNotice", value = {
            @Result(column = "notice_type", property = "noticeType"),
            @Result(column = "is_top", property = "top"),
            @Result(column = "published_at", property = "publishedAt")
    })
    @Select(FIELDS + VISIBLE + ORDER + " LIMIT #{limit}")
    List<PublicNotice> selectVisible(@Param("limit") int limit);

    @ResultMap("publicNotice")
    @Select(FIELDS + VISIBLE + " AND id = #{id}")
    PublicNotice selectVisibleById(@Param("id") long id);

    @Select("SELECT COUNT(*) FROM sys_notice WHERE " + VISIBLE)
    long countVisible();

    @ResultMap("publicNotice")
    @Select(FIELDS + VISIBLE + ORDER + " LIMIT #{size} OFFSET #{offset}")
    List<PublicNotice> selectVisiblePage(@Param("size") int size, @Param("offset") long offset);
}
