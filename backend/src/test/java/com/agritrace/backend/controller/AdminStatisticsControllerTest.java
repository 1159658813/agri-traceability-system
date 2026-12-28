package com.agritrace.backend.controller;

import com.agritrace.backend.config.AuthInterceptor;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.service.AdminStatisticsService;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.vo.admin.AdminStatisticsCounts;
import com.agritrace.backend.vo.admin.AdminStatisticsItem;
import com.agritrace.backend.vo.admin.AdminStatisticsOverview;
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

class AdminStatisticsControllerTest {
    private static final String OVERVIEW = "/api/admin/statistics/overview";
    private static final String TREND = "/api/admin/statistics/trend";
    private final AuthService auth = mock(AuthService.class);
    private final AdminStatisticsService service = mock(AdminStatisticsService.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new AdminStatisticsController(service, auth))
                .addInterceptors(new AuthInterceptor(new ObjectMapper(), auth)).build();
    }

    @Test
    void adminCanReadOverview() throws Exception {
        var counts = new AdminStatisticsCounts(4, 3, 2, 2, 1, 1, 3, 1, 1, 0, 1, 1);
        when(service.overview()).thenReturn(new AdminStatisticsOverview(counts,
                List.of(new AdminStatisticsItem("水果", 1)), 0, List.of()));
        mvc.perform(get(OVERVIEW).servletPath(OVERVIEW).session(session("ADMIN", true)))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.data.counts.activeFarmerCount").value(3))
                .andExpect(jsonPath("$.data.counts.submittedCount").value(1))
                .andExpect(jsonPath("$.data.categories[0].name").value("水果"));
        verify(service).overview();
    }

    @Test
    void anonymousDisabledAndFarmerCannotReadEitherEndpoint() throws Exception {
        for (String path : List.of(OVERVIEW, TREND)) {
            mvc.perform(get(path).servletPath(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).servletPath(path).session(session("ADMIN", false)))
                    .andExpect(status().isUnauthorized());
            mvc.perform(get(path).servletPath(path).session(session("FARMER", true)))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(service);
    }

    @Test
    void periodDefaultsToSixAndAllowsThreeAndTwelve() throws Exception {
        for (int months : new int[]{3, 6, 12}) {
            when(service.trend(months)).thenReturn(List.of(new AdminStatisticsItem("2026-12", 1)));
            var request = get(TREND).servletPath(TREND).session(session("ADMIN", true));
            if (months != 6) request.param("months", Integer.toString(months));
            mvc.perform(request).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].value").value(1));
            verify(service).trend(months);
        }
        verify(service, never()).overview();
    }

    @Test
    void invalidPeriodReturns400BeforeServiceCall() throws Exception {
        for (String value : List.of("0", "4", "99", "abc", "3.5")) {
            mvc.perform(get(TREND).servletPath(TREND).session(session("ADMIN", true)).param("months", value))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(400));
        }
        verifyNoInteractions(service);
    }

    @Test
    void noWriteEndpointsEvenWithValidAdminCsrfToken() throws Exception {
        var session = session("ADMIN", true);
        var token = AuthSession.issueCsrfToken(session);
        mvc.perform(post(OVERVIEW).servletPath(OVERVIEW).session(session).header("X-CSRF-Token", token))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(delete(TREND).servletPath(TREND).session(session).header("X-CSRF-Token", token))
                .andExpect(status().isMethodNotAllowed());
        verifyNoInteractions(service);
    }

    private MockHttpSession session(String role, boolean active) {
        var user = new LoginUser(1L, "test_user", "测试账号", role);
        when(auth.isActive(user)).thenReturn(active);
        var session = new MockHttpSession();
        session.setAttribute(AuthSession.USER, user);
        return session;
    }
}
