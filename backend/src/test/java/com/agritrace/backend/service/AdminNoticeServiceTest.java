package com.agritrace.backend.service;

import com.agritrace.backend.dao.AdminNoticeMapper;
import com.agritrace.backend.dto.admin.AdminNoticeForm;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminNoticeServiceTest {
    private final AdminNoticeMapper mapper=mock(AdminNoticeMapper.class);
    private final AdminNoticeService service=new AdminNoticeService(mapper);
    private final AdminNoticeForm form = new AdminNoticeForm("标题","正文","GENERAL",false,null);

    @Test void createAlwaysSavesDraftAndNormalizesText() {
        when(mapper.insertDraft(form,7L)).thenReturn(1);
        service.create(new AdminNoticeForm(" 标题 "," 正文 ","GENERAL",false,null),7L);
        verify(mapper).insertDraft(form,7L);
    }

    @Test void invalidFormDoesNotWrite() {
        var invalid=List.of(new AdminNoticeForm(" ","正文","GENERAL",false,null),
                new AdminNoticeForm("标题"," ","GENERAL",false,null),
                new AdminNoticeForm("标题","正文","OTHER",false,null),
                new AdminNoticeForm("标题","正文","GENERAL",null,null),
                new AdminNoticeForm("x".repeat(151),"正文","GENERAL",false,null),
                new AdminNoticeForm("标题","x".repeat(10001),"GENERAL",false,null));
        for(var item:invalid) assertEquals(400,assertThrows(AdminNoticeProblem.class,()->service.create(item,7)).getStatus());
        assertEquals(400,assertThrows(AdminNoticeProblem.class,()->service.create(null,7)).getStatus());
        verifyNoInteractions(mapper);
    }

    @Test void listValidatesFiltersAndComputesOffset() {
        when(mapper.count("DRAFT","POLICY","农业%")).thenReturn(30L);
        when(mapper.list("DRAFT","POLICY","农业%",10,10L)).thenReturn(List.of());
        assertEquals(30,service.list("DRAFT","POLICY"," 农业% ",2,10).total());
        verify(mapper).list("DRAFT","POLICY","农业%",10,10L);
        assertEquals(400,assertThrows(AdminNoticeProblem.class,()->service.list("BAD","","",1,10)).getStatus());
        assertEquals(400,assertThrows(AdminNoticeProblem.class,()->service.list("","","",0,51)).getStatus());
    }

    @Test void onlyDraftOrWithdrawnMayEdit() {
        when(mapper.lockStatus(1)).thenReturn("DRAFT","WITHDRAWN","PUBLISHED");
        service.update(1,form,7);
        service.update(1,form,7);
        assertEquals(409,assertThrows(AdminNoticeProblem.class,()->service.update(1,form,7)).getStatus());
        verify(mapper,times(2)).updateDraft(1,form,7);
    }

    @Test void publishAndRepublishRequireEditableStateAndDatabaseTimeGate() {
        when(mapper.lockStatus(1)).thenReturn("DRAFT","WITHDRAWN","PUBLISHED","DRAFT");
        when(mapper.publish(1,7)).thenReturn(1,1,0);
        service.publish(1,7);
        service.publish(1,7);
        assertEquals(409,assertThrows(AdminNoticeProblem.class,()->service.publish(1,7)).getStatus());
        assertEquals(409,assertThrows(AdminNoticeProblem.class,()->service.publish(1,7)).getStatus());
        verify(mapper,times(3)).publish(1,7);
    }

    @Test void withdrawOnlyPublishedNotice() {
        when(mapper.lockStatus(1)).thenReturn("PUBLISHED","WITHDRAWN","DRAFT");
        when(mapper.withdraw(1,7)).thenReturn(1);
        service.withdraw(1,7);
        assertThrows(AdminNoticeProblem.class,()->service.withdraw(1,7));
        assertThrows(AdminNoticeProblem.class,()->service.withdraw(1,7));
        verify(mapper).withdraw(1,7);
    }

    @Test void missingOrInvalidIdCannotMutate() {
        assertEquals(400,assertThrows(AdminNoticeProblem.class,()->service.publish(0,7)).getStatus());
        assertEquals(404,assertThrows(AdminNoticeProblem.class,()->service.withdraw(99,7)).getStatus());
        verify(mapper).lockStatus(99);
        verifyNoMoreInteractions(mapper);
    }

    @Test void explicitExpiryCanBeSavedForEditingButOnlyDatabaseAllowsPublishing() {
        AdminNoticeForm expired=new AdminNoticeForm("标题","正文","GENERAL",true,LocalDateTime.of(2000,1,1,0,0));
        when(mapper.insertDraft(expired,7)).thenReturn(1);
        service.create(expired,7);
        when(mapper.lockStatus(1)).thenReturn("DRAFT");
        assertEquals(409,assertThrows(AdminNoticeProblem.class,()->service.publish(1,7)).getStatus());
    }
}
