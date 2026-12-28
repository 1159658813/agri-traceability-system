package com.agritrace.backend.service.impl;

import com.agritrace.backend.dao.AdminBatchReviewMapper;
import com.agritrace.backend.service.BatchReviewProblem;
import com.agritrace.backend.service.CompletenessReviewService;
import com.agritrace.backend.vo.admin.BatchReviewLock;
import com.agritrace.backend.vo.admin.CompletenessReviewReport;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminBatchReviewServiceImplTest {
    private final AdminBatchReviewMapper mapper = mock(AdminBatchReviewMapper.class);
    private final CompletenessReviewService completeness = mock(CompletenessReviewService.class);
    private final AdminBatchReviewServiceImpl service = new AdminBatchReviewServiceImpl(mapper, completeness);
    private final CompletenessReviewReport ready = report(true);

    @BeforeEach
    void setup() {
        var lock = new BatchReviewLock();
        lock.setId(2L); lock.setStatus("SUBMITTED");
        when(mapper.lockBatch(2L)).thenReturn(lock);
        when(completeness.forAdmin(2L)).thenReturn(ready);
        when(mapper.canPublish(2L)).thenReturn(1);
    }

    @Test
    void normalBatchPublishesWithoutSampleMarkers() {
        when(mapper.publish(2L)).thenReturn(1);
        when(mapper.writeAudit(2L, 1L, "APPROVE", "已确认核对质检材料。通过")).thenReturn(1);
        service.review(2L, 1L, "APPROVE", "通过", true);
        verify(completeness).saveSnapshot(ready);
    }

    @Test
    void historicalSamplePublicationRetainsSampleIdentity() {
        when(mapper.isSample(2L)).thenReturn(1);
        when(mapper.publish(2L)).thenReturn(1);
        when(mapper.writeAudit(2L, 1L, "APPROVE", "【样例批次】已确认核对质检材料。")).thenReturn(1);
        service.review(2L, 1L, "APPROVE", "", true);
        verify(completeness).saveSnapshot(ready);
    }

    @Test
    void omittedConfirmationCannotPublish() {
        assertEquals(400, assertThrows(BatchReviewProblem.class, () -> service.review(2L, 1L, "APPROVE", "", null)).getStatus());
        verify(mapper, never()).publish(any());
    }

    @Test
    void missingEvidenceCannotPublishEvenWithConfirmation() {
        when(completeness.forAdmin(2L)).thenReturn(report(false));
        assertEquals(409, assertThrows(BatchReviewProblem.class, () -> service.review(2L, 1L, "APPROVE", "", true)).getStatus());
        verify(mapper, never()).publish(any());
    }

    @Test
    void inactiveLinkedArchiveCannotPublish() {
        when(mapper.canPublish(2L)).thenReturn(0);
        assertEquals(409, assertThrows(BatchReviewProblem.class, () -> service.review(2L, 1L, "APPROVE", "", true)).getStatus());
        verify(mapper, never()).publish(any());
    }

    @Test
    void rejectDoesNotRequireMaterialConfirmationOrReadyEvidence() {
        when(completeness.forAdmin(2L)).thenReturn(report(false));
        when(mapper.reject(2L)).thenReturn(1);
        when(mapper.writeAudit(2L, 1L, "REJECT", "缺少凭证")).thenReturn(1);
        service.review(2L, 1L, "REJECT", "缺少凭证", null);
        verify(mapper).reject(2L);
        verify(mapper, never()).publish(any());
        verify(completeness).saveSnapshot(report(false));
    }

    private static CompletenessReviewReport report(boolean ready) {
        return new CompletenessReviewReport(2L, "SUBMITTED", "RULES-test", BigDecimal.valueOf(100),
                BigDecimal.valueOf(100), List.of(), List.of(), List.of(), true, ready, List.of());
    }
}
