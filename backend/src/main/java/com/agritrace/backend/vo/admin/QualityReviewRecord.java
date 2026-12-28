package com.agritrace.backend.vo.admin;

import java.time.LocalDateTime;

public record QualityReviewRecord(Long id, LocalDateTime inspectedAt, String inspectionItem,
                                  String inspectionOrg, String reportNo, String conclusion, String remark) {
}
