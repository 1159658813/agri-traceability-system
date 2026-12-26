package com.agritrace.backend.vo.admin;

import java.time.LocalDateTime;

public record AdminLogisticsRow(
        Long id,
        Long batchId,
        String batchNo,
        String traceCode,
        String productName,
        String baseName,
        String originRegion,
        Long ownerId,
        String ownerUsername,
        String ownerName,
        String eventType,
        LocalDateTime eventAt,
        String publicCity,
        String detailPlace,
        String logisticsNo,
        String remark,
        Long recordedBy,
        String recorderUsername,
        String recorderName,
        LocalDateTime recordedAt
) {
}
