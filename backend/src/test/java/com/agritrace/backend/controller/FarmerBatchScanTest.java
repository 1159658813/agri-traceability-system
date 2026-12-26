package com.agritrace.backend.controller;

import com.agritrace.backend.config.AuthInterceptor;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.dao.FarmerBatchMapper;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.service.impl.FarmerBatchServiceImpl;
import com.agritrace.backend.vo.auth.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FarmerBatchScanTest {
    private static final String PATH = "/api/farmer/batches/by-trace-code";
    private static final String CODE = "DEMO-TRACE-011";
    private final FarmerBatchMapper mapper = mock(FarmerBatchMapper.class);
    private final AuthService authService = mock(AuthService.class);
    private final AuthInterceptor interceptor = new AuthInterceptor(new ObjectMapper(), authService);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new FarmerBatchController(new FarmerBatchServiceImpl(mapper)))
                .addInterceptors(interceptor).build();
    }

    @Test
    void ownerFindsOnlyBatchIdByTraceCode() throws Exception {
        when(mapper.findIdByTraceCode(11L, CODE)).thenReturn(27L);
        mvc.perform(get(PATH).servletPath(PATH).param("traceCode", CODE).session(session(11L, "FARMER")))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.data").value(27));
        verify(mapper).findIdByTraceCode(11L, CODE);
    }

    @Test
    void anotherFarmerCannotLocateBatch() throws Exception {
        when(mapper.findIdByTraceCode(11L, CODE)).thenReturn(27L);
        when(mapper.findIdByTraceCode(12L, CODE)).thenReturn(null);

        mvc.perform(get(PATH)
                        .servletPath(PATH)
                        .param("traceCode", CODE)
                        .session(session(12L, "FARMER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("批次不存在或无权访问"));

        verify(mapper).findIdByTraceCode(12L, CODE);
        verify(mapper, never()).findIdByTraceCode(11L, CODE);
    }

    @Test
    void anonymousLookupRequiresLogin() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH).param("traceCode", CODE))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(mapper);
    }

    @Test
    void administratorCannotUseFarmerLookup() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH).param("traceCode", CODE).session(session(1L, "ADMIN")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(mapper);
    }

    @Test
    void inactiveSessionCannotUseLookup() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthSession.USER, new LoginUser(11L, "disabled", "测试农户", "FARMER"));
        mvc.perform(get(PATH).servletPath(PATH).param("traceCode", CODE).session(session))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(mapper);
    }

    @Test
    void invalidAndMissingCodesAreRejectedBeforeQuery() throws Exception {
        MockHttpSession session = session(11L, "FARMER");
        mvc.perform(get(PATH).servletPath(PATH).param("traceCode", "bad/code").session(session))
                .andExpect(status().isBadRequest());
        mvc.perform(get(PATH).servletPath(PATH).session(session))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(mapper);
    }

    @Test
    void lookupPathDoesNotAllowWrites() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", PATH);
        request.setServletPath(PATH);
        request.setSession(session(11L, "FARMER"));
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
        verifyNoInteractions(mapper);
    }

    private MockHttpSession session(Long id, String role) {
        LoginUser user = new LoginUser(id, "test_user", "测试账号", role);
        when(authService.isActive(user)).thenReturn(true);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthSession.USER, user);
        return session;
    }
}
