package com.agritrace.backend.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

class GlobalExceptionHandlerTest {
    private MockMvc mvc;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new ProbeController())
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    private void verify(MvcResult result, int status, String message) throws Exception {
        assertEquals(status, result.getResponse().getStatus());
        assertEquals("no-store", result.getResponse().getHeader("Cache-Control"));
        var body = mapper.readTree(result.getResponse().getContentAsByteArray());
        assertEquals(status, body.get("code").asInt());
        assertEquals(message, body.get("message").asText());
        assertTrue(body.get("data").isNull());
    }

    @Test
    void invalidParameterAndMalformedBody() throws Exception {
        verify(mvc.perform(get("/probe/number").param("id", "secret-invalid-value")).andReturn(),
                400, "请求参数或内容格式不正确");
        verify(mvc.perform(get("/probe/number")).andReturn(),
                400, "请求参数或内容格式不正确");
        verify(mvc.perform(post("/probe/body").contentType(MediaType.APPLICATION_JSON).content("{broken")).andReturn(),
                400, "请求参数或内容格式不正确");
    }

    @Test
    void methodAndMediaPreserveHttpStatus() throws Exception {
        var response = mvc.perform(put("/probe/number")).andReturn();
        verify(response, 405, "请求方法不受支持");
        assertTrue(response.getResponse().getHeader("Allow").contains("GET"));
        verify(mvc.perform(post("/probe/body").contentType(MediaType.TEXT_PLAIN).content("wrong")).andReturn(),
                415, "请求内容类型不受支持");
    }

    @Test
    void uploadLimitAndUnexpectedError() throws Exception {
        verify(mvc.perform(get("/probe/upload")).andReturn(), 413, "上传文件超过允许大小");
        verify(mvc.perform(get("/probe/failure")).andReturn(), 500, "服务器内部错误");
    }

    @RestController
    @RequestMapping("/probe")
    static class ProbeController {
        @GetMapping("/number")
        ApiResponse<Integer> number(@RequestParam("id") int id) { return ApiResponse.success(id); }
        @PostMapping(value = "/body", consumes = MediaType.APPLICATION_JSON_VALUE)
        ApiResponse<Object> body(@RequestBody Object data) { return ApiResponse.success(data); }
        @GetMapping("/upload")
        Object upload() { throw new MaxUploadSizeExceededException(1024); }
        @GetMapping("/failure")
        Object failure() { throw new IllegalStateException("sensitive internal details"); }
    }
}
