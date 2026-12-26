package com.agritrace.backend.service;

import com.agritrace.backend.dao.FarmerProductionRecordMapper;
import com.agritrace.backend.dao.PublishedLogisticsMapper;
import com.agritrace.backend.dto.farmer.PublishedLogisticsForm;
import com.agritrace.backend.vo.farmer.BatchRecordInfo;
import com.agritrace.backend.vo.farmer.PublishedLogisticsRow;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PublishedLogisticsServiceTest {
    private static final Long OWNER = 11L;
    private static final Long BATCH = 27L;
    private static final String KEY = "0123456789abcdef0123456789abcdef";
    private final FarmerProductionRecordMapper batches = mock(FarmerProductionRecordMapper.class);
    private final PublishedLogisticsMapper mapper = mock(PublishedLogisticsMapper.class);
    private final PublishedLogisticsService service = new PublishedLogisticsService(batches, mapper);

    @Test
    void publishedOwnerAddsEventWithServerAccountAndNormalizedFields() {
        published();
        when(mapper.append(eq(OWNER), eq(BATCH), any())).thenReturn(1);
        service.append(OWNER, BATCH, form(" 济南市 "));
        var captor = ArgumentCaptor.forClass(PublishedLogisticsForm.class);
        verify(mapper).append(eq(OWNER), eq(BATCH), captor.capture());
        assertEquals("济南市", captor.getValue().publicCity());
        assertEquals("演示中转仓", captor.getValue().detailPlace());
        assertEquals(KEY, captor.getValue().requestKey());
    }

    @Test
    void wrongOwnerCannotAppendOrRead() {
        when(batches.lockBatch(12L, BATCH)).thenReturn(null);
        when(batches.findBatch(12L, BATCH)).thenReturn(null);
        assertEquals(404, assertThrows(FarmerRecordProblem.class,
                () -> service.append(12L, BATCH, form("济南市"))).getCode());
        assertEquals(404, assertThrows(FarmerRecordProblem.class,
                () -> service.list(12L, BATCH)).getCode());
        verifyNoInteractions(mapper);
    }

    @Test
    void unpublishedStatusesCannotUseNewEndpoint() {
        for (String status : List.of("DRAFT", "REJECTED", "SUBMITTED")) {
            when(batches.lockBatch(OWNER, BATCH)).thenReturn(batch(status));
            when(batches.findBatch(OWNER, BATCH)).thenReturn(batch(status));
            assertEquals(409, assertThrows(FarmerRecordProblem.class,
                    () -> service.append(OWNER, BATCH, form("济南市"))).getCode());
            assertEquals(409, assertThrows(FarmerRecordProblem.class,
                    () -> service.list(OWNER, BATCH)).getCode());
        }
        verifyNoInteractions(mapper);
    }

    @Test
    void invalidCityAndInvalidTimeDoNotWrite() {
        published();
        assertEquals(400, assertThrows(FarmerRecordProblem.class,
                () -> service.append(OWNER, BATCH, form("济南市某街道88号"))).getCode());
        assertEquals(400, assertThrows(FarmerRecordProblem.class,
                () -> service.append(OWNER, BATCH, new PublishedLogisticsForm("到达",
                        LocalDateTime.now().plusDays(1), "济南市", null, null, null, KEY))).getCode());
        assertEquals(400, assertThrows(FarmerRecordProblem.class,
                () -> service.append(OWNER, BATCH, new PublishedLogisticsForm("到达",
                        LocalDateTime.of(2020, 1, 1, 8, 0), "济南市", null, null, null, KEY))).getCode());
        verifyNoInteractions(mapper);
    }

    @Test
    void invalidTypeOrRequestKeyDoNotWrite() {
        published();
        var time = LocalDateTime.now().minusMinutes(1);
        assertEquals(400, assertThrows(FarmerRecordProblem.class,
                () -> service.append(OWNER, BATCH,
                        new PublishedLogisticsForm("非法状态", time, "济南市", null, null, null, KEY))).getCode());
        assertEquals(400, assertThrows(FarmerRecordProblem.class,
                () -> service.append(OWNER, BATCH,
                        new PublishedLogisticsForm("到达", time, "济南市", null, null, null, "invalid"))).getCode());
        verifyNoInteractions(mapper);
    }

    @Test
    void identicalRetryDoesNotInsertAgain() {
        published();
        var form = form("济南市");
        when(mapper.findByRequestKey(OWNER, BATCH, KEY)).thenReturn(saved(form));
        service.append(OWNER, BATCH, form);
        verify(mapper, never()).append(anyLong(), anyLong(), any());
    }

    @Test
    void reusedRequestKeyCannotChangeAnExistingEvent() {
        published();
        var form = form("济南市");
        when(mapper.findByRequestKey(OWNER, BATCH, KEY)).thenReturn(saved(form));
        var changed = new PublishedLogisticsForm("签收", form.eventAt(), form.publicCity(),
                form.detailPlace(), form.logisticsNo(), form.remark(), KEY);
        assertEquals(409, assertThrows(FarmerRecordProblem.class,
                () -> service.append(OWNER, BATCH, changed)).getCode());
        verify(mapper, never()).append(anyLong(), anyLong(), any());
    }

    @Test
    void failedInsertReturnsConflict() {
        published();
        when(mapper.append(eq(OWNER), eq(BATCH), any())).thenReturn(0);
        assertEquals(409, assertThrows(FarmerRecordProblem.class,
                () -> service.append(OWNER, BATCH, form("济南市"))).getCode());
    }

    private void published() {
        when(batches.lockBatch(OWNER, BATCH)).thenReturn(batch("PUBLISHED"));
    }

    private BatchRecordInfo batch(String status) {
        BatchRecordInfo info = new BatchRecordInfo();
        info.setStatus(status);
        info.setPlantingDate(LocalDate.of(2026, 1, 1));
        return info;
    }

    private PublishedLogisticsForm form(String city) {
        return new PublishedLogisticsForm("到达", LocalDateTime.now().minusMinutes(1).withNano(0),
                city, " 演示中转仓 ", "DEMO-01", "【演示】", KEY);
    }

    private PublishedLogisticsRow saved(PublishedLogisticsForm form) {
        PublishedLogisticsRow row = new PublishedLogisticsRow();
        row.setEventType(form.eventType());
        row.setEventAt(form.eventAt());
        row.setPublicCity(form.publicCity());
        row.setDetailPlace(form.detailPlace().trim());
        row.setLogisticsNo(form.logisticsNo());
        row.setRemark(form.remark());
        row.setCreatedBy(OWNER);
        return row;
    }
}
