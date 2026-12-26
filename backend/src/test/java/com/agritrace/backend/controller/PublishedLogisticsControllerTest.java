package com.agritrace.backend.controller;

import com.agritrace.backend.config.AuthInterceptor;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.dto.farmer.PublishedLogisticsForm;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.service.PublishedLogisticsService;
import com.agritrace.backend.vo.auth.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PublishedLogisticsControllerTest {
    private static final String PATH = "/api/farmer/batches/27/records/logistics";
    private final PublishedLogisticsService service = mock(PublishedLogisticsService.class);
    private final AuthService auth = mock(AuthService.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new PublishedLogisticsController(service))
                .addInterceptors(new AuthInterceptor(new ObjectMapper(), auth)).build();
    }

    @Test
    void anonymousUserCannotReadOrAppend() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(post(PATH).servletPath(PATH)).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void adminCannotUseFarmerEndpoint() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH).session(session("ADMIN")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void ownerCanReadAndAppendWithCsrfToken() throws Exception {
        when(service.list(11L, 27L)).thenReturn(List.of());
        var session = session("FARMER");
        mvc.perform(get(PATH).servletPath(PATH).session(session))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isArray());
        mvc.perform(post(PATH).servletPath(PATH).session(session)
                        .header("X-CSRF-Token", AuthSession.csrfToken(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"eventType":"到达","eventAt":"2026-10-26T10:30:00",
                                 "publicCity":"济南市","requestKey":"0123456789abcdef0123456789abcdef",
                                 "createdBy":999}
                                """))
                .andExpect(status().isOk());
        verify(service).append(11L, 27L, new PublishedLogisticsForm(
                "到达", LocalDateTime.of(2026, 10, 26, 10, 30), "济南市",
                null, null, null, "0123456789abcdef0123456789abcdef"));
    }

    @Test
    void missingCsrfOrMutationOfHistoryIsForbidden() throws Exception {
        var session = session("FARMER");
        String token = AuthSession.csrfToken(session);
        mvc.perform(post(PATH).servletPath(PATH).session(session)).andExpect(status().isForbidden());
        // 未映射的方法在 MVC 路由阶段就被拒绝，不一定进入拦截器。
        mvc.perform(put(PATH).servletPath(PATH).session(session).header("X-CSRF-Token", token))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(delete(PATH).servletPath(PATH).session(session).header("X-CSRF-Token", token))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(put(PATH + "/1").servletPath(PATH + "/1").session(session).header("X-CSRF-Token", token))
                .andExpect(status().isNotFound());
        AuthInterceptor interceptor = new AuthInterceptor(new ObjectMapper(), auth);
        for (String method : List.of("PUT", "DELETE")) {
            MockHttpServletRequest request = new MockHttpServletRequest(method, PATH);
            request.setServletPath(PATH);
            request.setSession(session);
            request.addHeader("X-CSRF-Token", token);
            MockHttpServletResponse response = new MockHttpServletResponse();
            assertFalse(interceptor.preHandle(request, response, new Object()));
            assertEquals(403, response.getStatus());
        }
        verifyNoInteractions(service);
    }

    private MockHttpSession session(String role) {
        LoginUser user = new LoginUser(11L, "test_user", "测试农户", role);
        when(auth.isActive(user)).thenReturn(true);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthSession.USER, user);
        AuthSession.issueCsrfToken(session);
        return session;
    }
}
