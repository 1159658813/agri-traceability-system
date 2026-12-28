package com.agritrace.backend.service;

import com.agritrace.backend.vo.admin.CompletenessReviewReport;
import org.springframework.stereotype.Service;

@Service
public class BatchCompletenessService {
    private final CompletenessReviewService completeness;

    public BatchCompletenessService(CompletenessReviewService completeness) {
        this.completeness = completeness;
    }

    public CompletenessReviewReport forFarmer(Long farmerId, Long batchId) {
        try {
            return completeness.forFarmer(farmerId, batchId);
        } catch (BatchReviewProblem problem) {
            throw new FarmerRecordProblem(problem.getStatus(), problem.getMessage());
        }
    }
}
