package com.agritrace.backend.controller;

import com.agritrace.backend.config.AuthInterceptor;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.dao.FarmerBatchMapper;
import com.agritrace.backend.dao.FarmerWorkspaceMapper;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.service.impl.FarmerBatchServiceImpl;
import com.agritrace.backend.service.impl.FarmerWorkspaceServiceImpl;
import com.agritrace.backend.vo.auth.LoginUser;
import com.agritrace.backend.vo.farmer.FarmerBatchCounts;
import com.agritrace.backend.vo.farmer.FarmerBatchRow;
import com.agritrace.backend.vo.farmer.FarmerRecentLogistics;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FarmerWorkspaceControllerTest {
    private static final String OVERVIEW = "/api/farmer/overview";
    private static final String BATCHES = "/api/farmer/batches";
    private final FarmerWorkspaceMapper workspace = mock(FarmerWorkspaceMapper.class);
    private final FarmerBatchMapper batches = mock(FarmerBatchMapper.class);
    private final AuthService auth = mock(AuthService.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(
                        new FarmerWorkspaceController(new FarmerWorkspaceServiceImpl(workspace)),
                        new FarmerBatchController(new FarmerBatchServiceImpl(batches)))
                .addInterceptors(new AuthInterceptor(new ObjectMapper(), auth)).build();
    }

    @Test
    void overviewReturnsCurrentOwnersCountsAndRecentLogistics() throws Exception {
        when(workspace.countBases(11L)).thenReturn(2);
        when(workspace.countProducts(11L)).thenReturn(3);
        when(workspace.countStatuses(11L)).thenReturn(new FarmerBatchCounts(10, 3, 2, 1, 4));
        FarmerRecentLogistics event = new FarmerRecentLogistics();
        event.setId(88L);
        event.setBatchId(27L);
        event.setEventType("运输");
        when(workspace.recentLogistics(11L)).thenReturn(List.of(event));

        mvc.perform(get(OVERVIEW).servletPath(OVERVIEW).param("ownerId", "99").session(session(11L, "FARMER")))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.data.baseCount").value(2))
                .andExpect(jsonPath("$.data.productCount").value(3))
                .andExpect(jsonPath("$.data.batchCount").value(10))
                .andExpect(jsonPath("$.data.draftCount").value(3))
                .andExpect(jsonPath("$.data.pendingCount").value(2))
                .andExpect(jsonPath("$.data.rejectedCount").value(1))
                .andExpect(jsonPath("$.data.publishedCount").value(4))
                .andExpect(jsonPath("$.data.recentLogistics[0].batchId").value(27));
        verify(workspace).countBases(11L);
        verify(workspace).countProducts(11L);
        verify(workspace).countStatuses(11L);
        verify(workspace).recentBatches(11L);
        verify(workspace).recentLogistics(11L);
        verifyNoMoreInteractions(workspace);
    }

    @Test
    void filterUsesSessionOwnerAndMatchingPagination() throws Exception {
        when(batches.count(11L, "PUBLISHED")).thenReturn(15L);
        FarmerBatchRow row = new FarmerBatchRow();
        row.setId(27L);
        row.setStatus("PUBLISHED");
        when(batches.list(11L, "PUBLISHED", 10, 10L)).thenReturn(List.of(row));

        mvc.perform(get(BATCHES).servletPath(BATCHES).param("ownerId", "99")
                        .param("status", "PUBLISHED").param("pageNum", "2").session(session(11L, "FARMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(15))
                .andExpect(jsonPath("$.data.pageNum").value(2))
                .andExpect(jsonPath("$.data.records[0].id").value(27));
        verify(batches).count(11L, "PUBLISHED");
        verify(batches).list(11L, "PUBLISHED", 10, 10L);
        verifyNoMoreInteractions(batches);
    }

    @Test
    void omittedFilterStillListsAllBatches() throws Exception {
        when(batches.count(11L, "ALL")).thenReturn(1L);
        mvc.perform(get(BATCHES).servletPath(BATCHES).session(session(11L, "FARMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));
        verify(batches).list(11L, "ALL", 10, 0L);
    }

    @Test
    void otherFarmerWithNoBatchesGetsEmptyPage() throws Exception {
        mvc.perform(get(BATCHES).servletPath(BATCHES).param("status", "PUBLISHED").session(session(12L, "FARMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0))
                .andExpect(jsonPath("$.data.records").isEmpty());
        verify(batches).count(12L, "PUBLISHED");
        verifyNoMoreInteractions(batches);
    }

    @Test
    void invalidStatusAndPaginationAreRejectedBeforeQuery() throws Exception {
        MockHttpSession session = session(11L, "FARMER");
        mvc.perform(get(BATCHES).servletPath(BATCHES).param("status", "INVALID").session(session))
                .andExpect(status().isBadRequest());
        mvc.perform(get(BATCHES).servletPath(BATCHES).param("pageSize", "51").session(session))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(batches);
    }

    @Test
    void anonymousAndAdministratorCannotReadFarmerData() throws Exception {
        MockHttpSession admin = session(1L, "ADMIN");
        for (String path : List.of(OVERVIEW, BATCHES)) {
            mvc.perform(get(path).servletPath(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).servletPath(path).session(admin)).andExpect(status().isForbidden());
        }
        verifyNoInteractions(workspace, batches);
    }

    private MockHttpSession session(Long id, String role) {
        LoginUser user = new LoginUser(id, "test_user", "测试账号", role);
        when(auth.isActive(user)).thenReturn(true);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthSession.USER, user);
        return session;
    }
}
