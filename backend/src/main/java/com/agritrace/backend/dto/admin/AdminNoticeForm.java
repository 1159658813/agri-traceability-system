package com.agritrace.backend.dto.admin;

import java.time.LocalDateTime;

public record AdminNoticeForm(String title, String content, String noticeType,
                              Boolean top, LocalDateTime expiresAt) {}
