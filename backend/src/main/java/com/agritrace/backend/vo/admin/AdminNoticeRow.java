package com.agritrace.backend.vo.admin;

import java.time.LocalDateTime;

public record AdminNoticeRow(Long id, String title, String content, String noticeType,
                             String status, boolean top, LocalDateTime publishedAt,
                             LocalDateTime expiresAt, LocalDateTime createdAt,
                             LocalDateTime updatedAt, Long createdBy, Long updatedBy,
                             String visibility) {}
