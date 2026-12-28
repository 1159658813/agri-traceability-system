package com.agritrace.backend.vo.admin;

public record AdminStatisticsCounts(
        long farmerCount, long activeFarmerCount,
        long baseCount, long activeBaseCount,
        long productCount, long activeProductCount,
        long batchCount, long draftCount, long submittedCount,
        long rejectedCount, long publishedCount, long pendingApplicationCount) {
}
