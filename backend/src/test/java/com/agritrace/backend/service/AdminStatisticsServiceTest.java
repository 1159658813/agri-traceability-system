package com.agritrace.backend.service;

import com.agritrace.backend.dao.AdminStatisticsMapper;
import com.agritrace.backend.vo.admin.AdminStatisticsCounts;
import com.agritrace.backend.vo.admin.AdminStatisticsItem;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminStatisticsServiceTest {
    private final AdminStatisticsMapper mapper = mock(AdminStatisticsMapper.class);
    private final AdminStatisticsService service = new AdminStatisticsService(mapper);

    @Test
    void overviewKeepsAllCountsAndSumsPublishedLogisticsOnly() {
        var counts = new AdminStatisticsCounts(5, 3, 4, 3, 6, 4, 9, 2, 3, 1, 3, 2);
        var categories = List.of(new AdminStatisticsItem("水果", 4), new AdminStatisticsItem("蔬菜", 2));
        var logistics = List.of(new AdminStatisticsItem("运输", 3), new AdminStatisticsItem("签收", 1));
        when(mapper.countOverview()).thenReturn(counts);
        when(mapper.countCategories()).thenReturn(categories);
        when(mapper.countLogisticsTypes()).thenReturn(logistics);
        var result = service.overview();
        assertEquals(counts, result.counts());
        assertEquals(categories, result.categories());
        assertEquals(4L, result.logisticsCount());
        assertEquals(logistics, result.logisticsTypes());
        verify(mapper, never()).countPublishedByMonth(any(), any());
    }

    @Test
    void emptyOverviewReportsZeroInsteadOfNull() {
        when(mapper.countOverview()).thenReturn(new AdminStatisticsCounts(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0));
        when(mapper.countCategories()).thenReturn(List.of());
        when(mapper.countLogisticsTypes()).thenReturn(List.of());
        var result = service.overview();
        assertEquals(0L, result.counts().batchCount());
        assertEquals(0L, result.logisticsCount());
        assertTrue(result.categories().isEmpty());
        assertTrue(result.logisticsTypes().isEmpty());
    }

    @Test
    void threeMonthTrendCrossesYearBoundaryAndFillsMissingMonths() {
        var start = LocalDateTime.of(2026, 11, 1, 0, 0);
        var end = LocalDateTime.of(2027, 2, 1, 0, 0);
        when(mapper.countPublishedByMonth(start, end)).thenReturn(List.of(
                new AdminStatisticsItem("2026-11", 2), new AdminStatisticsItem("2027-01", 1)));
        assertEquals(List.of(new AdminStatisticsItem("2026-11", 2),
                        new AdminStatisticsItem("2026-12", 0), new AdminStatisticsItem("2027-01", 1)),
                service.trendForMonth(3, YearMonth.of(2027, 1)));
        verify(mapper).countPublishedByMonth(start, end);
        verifyNoMoreInteractions(mapper);
    }

    @Test
    void sixAndTwelveMonthRangesIncludeCurrentMonthAndEmptyMonths() {
        when(mapper.countPublishedByMonth(any(), any())).thenReturn(List.of());
        var current = YearMonth.of(2026, 12);
        var six = service.trendForMonth(6, current);
        var twelve = service.trendForMonth(12, current);
        assertEquals(6, six.size());
        assertEquals("2026-07", six.get(0).name());
        assertEquals(12, twelve.size());
        assertEquals("2026-01", twelve.get(0).name());
        assertEquals("2026-12", twelve.get(11).name());
        assertTrue(twelve.stream().allMatch(item -> item.value() == 0));
        verify(mapper).countPublishedByMonth(LocalDateTime.of(2026, 7, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));
        verify(mapper).countPublishedByMonth(LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));
    }

    @Test
    void invalidPeriodsDoNotQueryDatabase() {
        for (int months : new int[]{0, -1, 4, 13}) {
            assertThrows(IllegalArgumentException.class, () -> service.trendForMonth(months, YearMonth.of(2026, 12)));
        }
        verifyNoInteractions(mapper);
    }
}
