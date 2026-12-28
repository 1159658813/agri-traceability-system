package com.agritrace.backend.controller;

import com.agritrace.backend.config.AuthInterceptor;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.service.AdminArchiveService;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.vo.admin.AdminArchivePage;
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

class AdminArchiveControllerTest {
    private final AuthService auth = mock(AuthService.class);
    private final AdminArchiveService service = mock(AdminArchiveService.class);
    private MockMvc mvc;
    private static final String PATH = "/api/admin/archives";
    @BeforeEach void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new AdminArchiveController(service, auth))
                .addInterceptors(new AuthInterceptor(new ObjectMapper(), auth)).build();
    }
    @Test void permissions() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).servletPath(PATH).session(session("FARMER",true))).andExpect(status().isForbidden());
        mvc.perform(get(PATH).servletPath(PATH).session(session("ADMIN",false))).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
    @Test void adminCanQueryAndInvalidPageIs400() throws Exception {
        when(service.list("BATCH","","",1,10)).thenReturn(new AdminArchivePage(0,List.of()));
        var admin = session("ADMIN",true);
        mvc.perform(get(PATH).servletPath(PATH).session(admin)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(get(PATH).servletPath(PATH).session(admin).param("pageNum","x")).andExpect(status().isBadRequest());
        verify(service).list("BATCH","","",1,10);
        verifyNoMoreInteractions(service);
    }
    private MockHttpSession session(String role,boolean active) {
        var user = new LoginUser(1L,"test","账号",role);
        when(auth.isActive(user)).thenReturn(active);
        var session = new MockHttpSession();
        session.setAttribute(AuthSession.USER,user);
        return session;
    }
}
