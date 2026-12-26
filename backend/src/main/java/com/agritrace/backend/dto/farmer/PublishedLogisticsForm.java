package com.agritrace.backend.dto.farmer;

import java.time.LocalDateTime;

public record PublishedLogisticsForm(
        String eventType,
        LocalDateTime eventAt,
        String publicCity,
        String detailPlace,
        String logisticsNo,
        String remark,
        String requestKey
) {
}
