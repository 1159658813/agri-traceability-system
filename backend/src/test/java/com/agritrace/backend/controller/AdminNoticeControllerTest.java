package com.agritrace.backend.controller;

import com.agritrace.backend.config.AuthInterceptor;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.service.AdminNoticeService;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.vo.admin.AdminNoticePage;
import com.agritrace.backend.vo.auth.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdminNoticeControllerTest {
    private static final String PATH="/api/admin/notices";
    private final AuthService auth=mock(AuthService.class);
    private final AdminNoticeService service=mock(AdminNoticeService.class);
    private MockMvc mvc;

    @BeforeEach void setup() {
        mvc=MockMvcBuilders.standaloneSetup(new AdminNoticeController(service,auth))
                .addInterceptors(new AuthInterceptor(new ObjectMapper(),auth)).build();
    }

    @Test void unauthenticatedFarmerAndInactiveAdminAreDenied() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).servletPath(PATH).session(session("FARMER",true))).andExpect(status().isForbidden());
        mvc.perform(get(PATH).servletPath(PATH).session(session("ADMIN",false))).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test void writeRequiresCsrfAndUsesSessionIdentity() throws Exception {
        String path=PATH+"/1/publish";
        var admin=session("ADMIN",true);
        mvc.perform(post(path).servletPath(path).session(admin)).andExpect(status().isForbidden());
        mvc.perform(post(path).servletPath(path).session(admin).header("X-CSRF-Token","wrong")).andExpect(status().isForbidden());
        mvc.perform(post(path).servletPath(path).session(admin).header("X-CSRF-Token","token"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store"));
        verify(service).publish(1,7);
    }

    @Test void adminCanReadAndCreateWithToken() throws Exception {
        var admin=session("ADMIN",true);
        when(service.list("","","",1,10)).thenReturn(new AdminNoticePage(0,List.of()));
        mvc.perform(get(PATH).servletPath(PATH).session(admin)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control","no-store"));
        mvc.perform(post(PATH).servletPath(PATH).session(admin).header("X-CSRF-Token","token")
                .contentType("application/json").content("{\"title\":\"标题\",\"content\":\"正文\",\"noticeType\":\"GENERAL\",\"top\":false}"))
                .andExpect(status().isOk());
        verify(service).create(argThat(form->form.title().equals("标题") && !form.top()),eq(7L));
    }

    @Test void malformedInputReturns400WithoutCallingService() throws Exception {
        var admin=session("ADMIN",true);
        mvc.perform(get(PATH).servletPath(PATH).session(admin).param("pageNum","bad"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(PATH).servletPath(PATH).session(admin).header("X-CSRF-Token","token")
                .contentType("application/json").content("{\"expiresAt\":\"not-a-date\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    private MockHttpSession session(String role,boolean active) {
        var user=new LoginUser(7L,"test","账号",role);
        when(auth.isActive(user)).thenReturn(active);
        var session=new MockHttpSession();
        session.setAttribute(AuthSession.USER,user);
        session.setAttribute(AuthSession.CSRF_TOKEN,"token");
        return session;
    }
}
