package com.agritrace.backend.dto.admin;

import java.time.LocalDateTime;

public record AdminLogisticsQuery(
        Long batchId,
        String keyword,
        String farmer,
        String eventType,
        LocalDateTime fromAt,
        LocalDateTime toAt
) {
}
