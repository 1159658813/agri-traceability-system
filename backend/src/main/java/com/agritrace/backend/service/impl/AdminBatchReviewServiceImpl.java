package com.agritrace.backend.service.impl;

import com.agritrace.backend.dao.AdminBatchReviewMapper;
import com.agritrace.backend.service.AdminBatchReviewService;
import com.agritrace.backend.service.BatchReviewProblem;
import com.agritrace.backend.vo.admin.BatchReviewLock;
import com.agritrace.backend.vo.admin.BatchReviewPage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.agritrace.backend.service.CompletenessReviewService;
import com.agritrace.backend.vo.admin.CompletenessReviewReport;


@Service
public class AdminBatchReviewServiceImpl implements AdminBatchReviewService {
    private final AdminBatchReviewMapper mapper;
    private final CompletenessReviewService completeness;


    public AdminBatchReviewServiceImpl(AdminBatchReviewMapper mapper,CompletenessReviewService completeness) {
        this.mapper = mapper;
        this.completeness = completeness;
    }

    @Override
    @Transactional(readOnly = true)
    public BatchReviewPage list(String status, int pageNum, int pageSize) {
        if (!("ALL".equals(status) || "SUBMITTED".equals(status)
                || "PUBLISHED".equals(status) || "REJECTED".equals(status))) {
            throw new BatchReviewProblem(400, "筛选状态不正确");
        }
        if (pageNum < 1 || pageNum > 100000 || pageSize < 1 || pageSize > 50) {
            throw new BatchReviewProblem(400, "分页参数不正确");
        }
        long offset = ((long) pageNum - 1) * pageSize;
        return new BatchReviewPage(mapper.count(status), pageNum, pageSize,
                mapper.list(status, pageSize, offset));
    }

    @Override
    @Transactional
    public void review(Long id, Long reviewerId, String decision, String comment, Boolean materialsChecked) {
        if (id == null || id < 1 || reviewerId == null) {
            throw new BatchReviewProblem(400, "批次编号不正确");
        }
        if (!("APPROVE".equals(decision) || "REJECT".equals(decision))) {
            throw new BatchReviewProblem(400, "审核决定不正确");
        }
        String note = comment == null ? "" : comment.trim();
        if (note.length() > 450 || ("REJECT".equals(decision) && note.isBlank())) {
            throw new BatchReviewProblem(400, "驳回必须填写原因，审核意见最多450字");
        }
        BatchReviewLock batch = mapper.lockBatch(id);
        if (batch == null) {
            throw new BatchReviewProblem(404, "批次不存在");
        }
        if (!"SUBMITTED".equals(batch.getStatus())) {
            throw new BatchReviewProblem(409, "批次状态已变化，请刷新页面");
        }
        CompletenessReviewReport report = completeness.forAdmin(id);
        int updated;
        if ("APPROVE".equals(decision)) {
            if (!Boolean.TRUE.equals(materialsChecked)) {
                throw new BatchReviewProblem(400, "请先核对质检报告及关联凭证并确认");
            }
            if (mapper.canPublish(id) != 1 || !report.publicationReady()) {
                throw new BatchReviewProblem(409, "批次关联档案、完整性或质检凭证不满足发布要求，请查看评分详情");
            }
            boolean sample = mapper.isSample(id) > 0;
            updated = mapper.publish(id);
            note = (sample ? "【样例批次】" : "") + "已确认核对质检材料。" + note;
        } else {
            updated = mapper.reject(id);
        }
        if (updated != 1 || mapper.writeAudit(id, reviewerId, decision, note) != 1) {
            throw new BatchReviewProblem(409, "审核未完成，状态已回滚，请重试");
        }
        completeness.saveSnapshot(report);
    }
}
