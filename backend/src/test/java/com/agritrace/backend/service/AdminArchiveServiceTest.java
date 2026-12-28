package com.agritrace.backend.service;

import com.agritrace.backend.dao.AdminArchiveMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminArchiveServiceTest {
    private final AdminArchiveMapper mapper = mock(AdminArchiveMapper.class);
    private final AdminArchiveService service = new AdminArchiveService(mapper);

    @Test
    void validatesFiltersBeforeQuery() {
        assertThrows(IllegalArgumentException.class, () -> service.list("INVALID","","",1,10));
        assertThrows(IllegalArgumentException.class, () -> service.list("QUALITY","","DRAFT",1,10));
        assertThrows(IllegalArgumentException.class, () -> service.list("BATCH","","",0,10));
        assertThrows(IllegalArgumentException.class, () -> service.list("BATCH","","",1,51));
        verifyNoInteractions(mapper);
    }

    @Test
    void paginatesAndTrimsFilters() {
        when(mapper.count("BATCH","草莓","DRAFT")).thenReturn(22L);
        when(mapper.list("BATCH","草莓","DRAFT",10,10L)).thenReturn(List.of());
        var page = service.list("BATCH"," 草莓 ","DRAFT",2,10);
        assertEquals(22,page.total());
        verify(mapper).list("BATCH","草莓","DRAFT",10,10L);
    }

    @Test
    void outOfRangeDoesNotQueryRows() {
        assertEquals(0, service.list("PRODUCT","","",1,10).total());
        verify(mapper,never()).list(anyString(),anyString(),anyString(),anyInt(),anyLong());
    }
}
