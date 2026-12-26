package com.agritrace.backend.controller;

import com.agritrace.backend.config.AuthInterceptor;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.service.AuthService;
import com.agritrace.backend.service.TracePhotoService;
import com.agritrace.backend.vo.attachment.PublicPhoto;
import com.agritrace.backend.vo.auth.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TracePhotoControllerTest {
    private static final String FARMER = "/api/farmer/batches/27/photos";
    private static final String ADMIN = "/api/admin/batches/27/photos";
    private static final String PUBLIC = "/api/public/traces/DEMO-TRACE-011/photos";
    private final TracePhotoService service = mock(TracePhotoService.class);
    private final AuthService auth = mock(AuthService.class);
    private MockMvc mvc;
    @TempDir
    Path directory;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new TracePhotoController(service))
                .addInterceptors(new AuthInterceptor(new ObjectMapper(), auth)).build();
    }

    @Test
    void privateListAndImageNeedCorrectRole() throws Exception {
        mvc.perform(get(FARMER).servletPath(FARMER)).andExpect(status().isUnauthorized());
        mvc.perform(get(FARMER + "/1").servletPath(FARMER + "/1")
                        .session(session(1L, "ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get(ADMIN).servletPath(ADMIN).session(session(11L, "FARMER")))
                .andExpect(status().isForbidden());
        mvc.perform(get(ADMIN + "/1").servletPath(ADMIN + "/1")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void farmerUploadUsesSessionOwnerAndDefaultPrivateVisibility() throws Exception {
        MockMultipartFile file = file();
        MockHttpSession session = session(11L, "FARMER");
        mvc.perform(multipart(FARMER).file(file).servletPath(FARMER).session(session)
                        .header("X-CSRF-Token", AuthSession.csrfToken(session))
                        .param("relatedType", "BATCH").param("farmerId", "12"))
                .andExpect(status().isOk());
        verify(service).upload(eq(11L), eq(27L), eq("BATCH"), isNull(), eq(false), any());
    }

    @Test
    void uploadAndDeleteRequireCsrfAndAdminCannotUpload() throws Exception {
        MockHttpSession farmer = session(11L, "FARMER");
        mvc.perform(multipart(FARMER).file(file()).servletPath(FARMER).session(farmer)
                        .param("relatedType", "BATCH"))
                .andExpect(status().isForbidden());
        mvc.perform(delete(FARMER + "/1").servletPath(FARMER + "/1").session(farmer))
                .andExpect(status().isForbidden());
        MockHttpSession admin = session(1L, "ADMIN");
        mvc.perform(multipart(FARMER).file(file()).servletPath(FARMER).session(admin)
                        .header("X-CSRF-Token", AuthSession.csrfToken(admin)).param("relatedType", "BATCH"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void ownerDeleteWithCsrfAndAdminReadAreAvailable() throws Exception {
        MockHttpSession farmer = session(11L, "FARMER");
        mvc.perform(delete(FARMER + "/1").servletPath(FARMER + "/1").session(farmer)
                        .header("X-CSRF-Token", AuthSession.csrfToken(farmer)))
                .andExpect(status().isOk());
        verify(service).delete(11L, 27L, 1L);
        mvc.perform(get(ADMIN).servletPath(ADMIN).session(session(1L, "ADMIN")))
                .andExpect(status().isOk());
        verify(service).listAdmin(27L);
    }

    @Test
    void publicListAndImageExposeNoStoragePathAndAreNotCached() throws Exception {
        when(service.listPublic("DEMO-TRACE-011")).thenReturn(List.of(new PublicPhoto(1L, "BATCH")));
        mvc.perform(get(PUBLIC).servletPath(PUBLIC))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].relatedType").value("BATCH"))
                .andExpect(jsonPath("$.data[0].uploadedBy").doesNotExist())
                .andExpect(jsonPath("$.data[0].fileUrl").doesNotExist());
        Path path = directory.resolve("photo.jpg");
        Files.write(path, new byte[]{1, 2, 3});
        when(service.publicPhoto("DEMO-TRACE-011", 1L)).thenReturn(path);
        mvc.perform(get(PUBLIC + "/1").servletPath(PUBLIC + "/1"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));
    }

    private MockMultipartFile file() {
        return new MockMultipartFile("file", "photo.jpg", "image/jpeg", new byte[]{1});
    }

    private MockHttpSession session(Long id, String role) {
        LoginUser user = new LoginUser(id, "test", "测试账号", role);
        when(auth.isActive(user)).thenReturn(true);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthSession.USER, user);
        AuthSession.issueCsrfToken(session);
        return session;
    }
}
