package com.agritrace.backend.controller;

import com.agritrace.backend.dto.portal.PublicNoticePage;
import com.agritrace.backend.service.PublicPortalService;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PublicNoticeControllerTest {
    @Test void publicPageAndMissingDetailAreNeverCached() {
        var service=mock(PublicPortalService.class);
        var controller=new PublicPortalController(service);
        when(service.noticePage(1,10)).thenReturn(new PublicNoticePage(0,List.of()));
        assertEquals("no-store",controller.noticePage(1,10).getHeaders().getCacheControl());
        var missing=controller.notice(1);
        assertEquals(404,missing.getStatusCode().value());
        assertEquals("no-store",missing.getHeaders().getCacheControl());
        assertEquals(400,controller.noticePage(0,10).getStatusCode().value());
        assertEquals(400,controller.notices(21).getStatusCode().value());
        verify(service).noticePage(1,10);
        verify(service).notice(1);
        verifyNoMoreInteractions(service);
    }
}
