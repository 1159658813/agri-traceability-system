package com.agritrace.backend.controller;

import com.agritrace.backend.config.AuthInterceptor;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.service.AdminLogisticsProblem;
import com.agritrace.backend.service.AdminLogisticsService;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.vo.admin.AdminLogisticsPage;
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

class AdminLogisticsControllerTest {
    private static final String PATH = "/api/admin/logistics";
    private final AuthService auth = mock(AuthService.class);
    private final AdminLogisticsService service = mock(AdminLogisticsService.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new AdminLogisticsController(service, auth))
                .addInterceptors(new AuthInterceptor(new ObjectMapper(), auth)).build();
    }

    @Test
    void administratorCanReadAndParametersArePassedThrough() throws Exception {
        when(service.list(27L, "BT", "农户", "运输", "2026-12-01", "2026-12-26", 2, 10))
                .thenReturn(new AdminLogisticsPage(11, 2, 10, List.of()));
        mvc.perform(get(PATH).servletPath(PATH).session(session("ADMIN", true))
                        .param("batchId", "27").param("keyword", "BT").param("farmer", "农户")
                        .param("eventType", "运输").param("fromDate", "2026-12-01").param("toDate", "2026-12-26")
                        .param("pageNum", "2").param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.data.total").value(11))
                .andExpect(jsonPath("$.data.pageNum").value(2))
                .andExpect(jsonPath("$.data.records").isArray());
        verify(service).list(27L, "BT", "农户", "运输", "2026-12-01", "2026-12-26", 2, 10);
    }

    @Test
    void anonymousInactiveAndFarmerCannotRead() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).servletPath(PATH).session(session("ADMIN", false)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).servletPath(PATH).session(session("FARMER", true)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void invalidFilterIsReturnedAsBusinessError() throws Exception {
        when(service.list(null, null, null, "不存在", null, null, 1, 20))
                .thenThrow(new AdminLogisticsProblem(400, "物流事件类型不正确"));
        mvc.perform(get(PATH).servletPath(PATH).session(session("ADMIN", true)).param("eventType", "不存在"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("物流事件类型不正确"));
    }

    @Test
    void noWriteEndpointsExistEvenForAdministrator() throws Exception {
        var session = session("ADMIN", true);
        String token = AuthSession.issueCsrfToken(session);
        mvc.perform(post(PATH).servletPath(PATH).session(session).header("X-CSRF-Token", token))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(put(PATH).servletPath(PATH).session(session).header("X-CSRF-Token", token))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(delete(PATH).servletPath(PATH).session(session).header("X-CSRF-Token", token))
                .andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(service);
    }

    private MockHttpSession session(String role, boolean active) {
        LoginUser user = new LoginUser(1L, "test_user", "测试账号", role);
        when(auth.isActive(user)).thenReturn(active);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthSession.USER, user);
        return session;
    }
}
