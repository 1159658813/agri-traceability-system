package com.agritrace.backend.service;

import com.agritrace.backend.dao.PublicNoticeMapper;
import com.agritrace.backend.dao.PublicStatisticsMapper;
import com.agritrace.backend.dto.portal.PublicNotice;
import com.agritrace.backend.service.impl.PublicPortalServiceImpl;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PublicNoticePageTest {
    private final PublicNoticeMapper mapper=mock(PublicNoticeMapper.class);
    private final PublicPortalService service=new PublicPortalServiceImpl(mock(PublicStatisticsMapper.class),mapper);

    @Test void publicPageReadsCorrectOffsetAndTotal() {
        var item=new PublicNotice();
        item.setId(1L);
        when(mapper.countVisible()).thenReturn(25L);
        when(mapper.selectVisiblePage(10,20)).thenReturn(List.of(item));
        var page=service.noticePage(3,10);
        assertEquals(25,page.total());
        assertEquals(List.of(item),page.records());
    }

    @Test void pageBeyondEndAvoidsListQuery() {
        when(mapper.countVisible()).thenReturn(0L);
        assertTrue(service.noticePage(1,10).records().isEmpty());
        verify(mapper).countVisible();
        verifyNoMoreInteractions(mapper);
    }

    @Test void invalidPageRejected() {
        assertThrows(IllegalArgumentException.class,()->service.noticePage(0,10));
        assertThrows(IllegalArgumentException.class,()->service.noticePage(1,21));
        verifyNoInteractions(mapper);
    }
}
