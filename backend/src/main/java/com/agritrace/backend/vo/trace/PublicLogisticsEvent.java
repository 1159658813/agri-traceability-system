package com.agritrace.backend.vo.trace;

import java.time.LocalDateTime;

public record PublicLogisticsEvent(
        String eventType,
        LocalDateTime eventAt,
        String publicCity,
        LocalDateTime recordedAt
) {
}
