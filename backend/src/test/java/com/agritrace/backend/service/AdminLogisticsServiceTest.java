package com.agritrace.backend.service;

import com.agritrace.backend.dao.AdminLogisticsMapper;
import com.agritrace.backend.dto.admin.AdminLogisticsQuery;
import com.agritrace.backend.vo.admin.AdminLogisticsRow;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminLogisticsServiceTest {
    private final AdminLogisticsMapper mapper = mock(AdminLogisticsMapper.class);
    private final AdminLogisticsService service = new AdminLogisticsService(mapper);

    @Test
    void combinesFiltersWithInclusiveDatesAndDatabasePagination() {
        when(mapper.count(any())).thenReturn(43L);
        var row = new AdminLogisticsRow(5L, 27L, "BT-01", "DEMO-TRACE-01", "草莓",
                "演示基地", "山东省 · 济南市", 11L, "farmer1", "演示农户",
                "到达", LocalDateTime.of(2026, 12, 26, 10, 0), "青岛市",
                "演示中转仓", "DEMO-01", "【演示】", 11L, "farmer1", "演示农户",
                LocalDateTime.of(2026, 12, 26, 10, 5));
        when(mapper.list(any(), eq(20), eq(20L))).thenReturn(List.of(row));

        var page = service.list(27L, "  BT_% ", " 演示农户 ", " 到达 ",
                "2026-12-01", "2026-12-26", 2, 20);

        var captor = ArgumentCaptor.forClass(AdminLogisticsQuery.class);
        verify(mapper).count(captor.capture());
        var query = captor.getValue();
        assertEquals(27L, query.batchId());
        assertEquals("BT_%", query.keyword());
        assertEquals("演示农户", query.farmer());
        assertEquals("到达", query.eventType());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), query.fromAt());
        assertEquals(LocalDateTime.of(2026, 12, 26, 23, 59, 59), query.toAt());
        verify(mapper).list(query, 20, 20L);
        assertEquals(43, page.total());
        assertEquals(2, page.pageNum());
        assertEquals(List.of(row), page.records());
    }

    @Test
    void blanksAreNoFilterAndEmptyPageDoesNotReadRows() {
        var page = service.list(null, " ", "", null, "", null, 1, 20);
        verify(mapper).count(new AdminLogisticsQuery(null, null, null, null, null, null));
        verify(mapper, never()).list(any(), anyInt(), anyLong());
        assertEquals(0, page.total());
        assertTrue(page.records().isEmpty());
    }

    @Test
    void pageBeyondMatchingRowsPreservesTotal() {
        when(mapper.count(any())).thenReturn(21L);
        var page = service.list(null, null, null, null, null, null, 3, 20);
        assertEquals(21, page.total());
        assertTrue(page.records().isEmpty());
        verify(mapper, never()).list(any(), anyInt(), anyLong());
    }

    @Test
    void rejectsInvalidPaginationBatchAndTypeBeforeDatabaseQuery() {
        assertBad(() -> service.list(null, null, null, null, null, null, 0, 20));
        assertBad(() -> service.list(null, null, null, null, null, null, 1, 51));
        assertBad(() -> service.list(0L, null, null, null, null, null, 1, 20));
        assertBad(() -> service.list(null, null, null, "伪造状态", null, null, 1, 20));
        verifyNoInteractions(mapper);
    }

    @Test
    void rejectsInvalidDatesAndExcessiveKeywords() {
        assertBad(() -> service.list(null, null, null, null, "2026-02-30", null, 1, 20));
        assertBad(() -> service.list(null, null, null, null, "2026-12-30", "2026-12-01", 1, 20));
        assertBad(() -> service.list(null, null, null, null, "0999-01-01", null, 1, 20));
        assertBad(() -> service.list(null, "a".repeat(101), null, null, null, null, 1, 20));
        assertBad(() -> service.list(null, null, "a".repeat(81), null, null, null, 1, 20));
        verifyNoInteractions(mapper);
    }

    private void assertBad(org.junit.jupiter.api.function.Executable action) {
        assertEquals(400, assertThrows(AdminLogisticsProblem.class, action).getStatus());
    }
}
