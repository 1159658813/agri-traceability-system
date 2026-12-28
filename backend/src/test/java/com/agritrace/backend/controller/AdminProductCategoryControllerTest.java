package com.agritrace.backend.controller;

import com.agritrace.backend.config.AuthInterceptor;
import com.agritrace.backend.config.AuthSession;
import com.agritrace.backend.dto.admin.AdminProductCategoryForm;
import com.agritrace.backend.service.*;
import com.agritrace.backend.vo.admin.AdminProductCategoryRow;
import com.agritrace.backend.vo.auth.LoginUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdminProductCategoryControllerTest {
    private static final String PATH="/api/admin/product-categories";
    private int reads,writes;
    private AdminProductCategoryForm received;
    private MockMvc mvc;
    private final AuthService auth = new AuthService() {
        public LoginUser verify(String username,String password){return null;}
        public boolean isActive(LoginUser user){return user.id()==7L;}
    };
    @BeforeEach void setup(){
        var service=new AdminProductCategoryService(){
            public List<AdminProductCategoryRow> list(){reads++;return List.of(new AdminProductCategoryRow(1L,"谷物类",50,1,4L));}
            public void create(AdminProductCategoryForm form){writes++;received=form;}
        };
        mvc=MockMvcBuilders.standaloneSetup(new AdminProductCategoryController(service,auth))
            .addInterceptors(new AuthInterceptor(new ObjectMapper(),auth)).build();
    }
    private MockHttpSession session(String role,long id){
        var s=new MockHttpSession();
        s.setAttribute(AuthSession.USER,new LoginUser(id,"account","账号",role));
        s.setAttribute(AuthSession.CSRF_TOKEN,"token");
        return s;
    }
    @Test void onlyActiveAdministratorCanRead() throws Exception {
        mvc.perform(get(PATH).servletPath(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).servletPath(PATH).session(session("FARMER",7))).andExpect(status().isForbidden());
        mvc.perform(get(PATH).servletPath(PATH).session(session("ADMIN",9))).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).servletPath(PATH).session(session("ADMIN",7))).andExpect(status().isOk())
            .andExpect(header().string("Cache-Control","no-store"));
        assertEquals(1,reads);
    }
    @Test void createRequiresAdminAndCsrf() throws Exception {
        String body="{\"categoryName\":\"食用菌类\",\"sortOrder\":240}";
        mvc.perform(post(PATH).servletPath(PATH).session(session("FARMER",7)).header("X-CSRF-Token","token")
            .contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post(PATH).servletPath(PATH).session(session("ADMIN",7)).contentType("application/json").content(body))
            .andExpect(status().isForbidden());
        mvc.perform(post(PATH).servletPath(PATH).session(session("ADMIN",7)).header("X-CSRF-Token","wrong")
            .contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post(PATH).servletPath(PATH).session(session("ADMIN",7)).header("X-CSRF-Token","token")
            .contentType("application/json").content(body)).andExpect(status().isOk());
        assertEquals(1,writes);
        assertEquals(new AdminProductCategoryForm("食用菌类",240),received);
    }
}
