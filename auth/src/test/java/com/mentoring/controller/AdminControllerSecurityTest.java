package com.mentoring.controller;

import com.mentoring.controller.AdminController;
import com.mentoring.service.AuthService;
import com.mentoring.service.WebSecurityConfig;
import com.mentoring.service.jwt.AuthEntryPointJwt;
import com.mentoring.service.jwt.JwtUtils;
import com.mentoring.service.user.UserDetailsServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static com.mentoring.model.ERole.ROLE_ADMIN;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminController.class)                               // only web, without Mongo
@Import({WebSecurityConfig.class, AuthEntryPointJwt.class})      // my real security config, not the default one
class AdminControllerSecurityTest {

    private static final String URL = "/auth/admin/users/eve/roles";
    private static final String BODY = """
            {"roles":["ROLE_ADMIN"]}""";

    @Autowired
    MockMvc mvc;

    @MockBean
    AuthService authService;
    // dependency asked by the dependencies required by AuthTokenFilter and WebSecurityConfig
    @MockBean
    UserDetailsServiceImpl userDetailsService;
    @MockBean
    JwtUtils jwtUtils;

    @Test
    @WithMockUser(roles = "USER")
    void user_isForbidden() throws Exception {
        mvc.perform(put(URL).contentType(APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verify(authService, never()).changeRoles(anyString(), any());   // logic does not execute
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_canChangeRoles() throws Exception {
        mvc.perform(put(URL).contentType(APPLICATION_JSON).content(BODY))
                .andExpect(status().isNoContent());
        verify(authService).changeRoles("eve", Set.of(ROLE_ADMIN));
    }

    @Test
    void anonymous_isUnauthorized() throws Exception {
        mvc.perform(put(URL).contentType(APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }
}