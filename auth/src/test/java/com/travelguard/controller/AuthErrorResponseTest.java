package com.travelguard.controller;

import com.travelguard.exception.UserAlreadyExistsException;
import com.travelguard.exception.UserNotFoundException;
import com.travelguard.service.AuthService;
import com.travelguard.service.WebSecurityConfig;
import com.travelguard.service.jwt.AuthEntryPointJwt;
import com.travelguard.service.jwt.JwtUtils;
import com.travelguard.service.user.UserDetailsServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contractul de erori din auth: status + application/problem+json, cu SecurityConfig-ul real.
 * MockMvc e suficient aici: handler-ul întoarce răspunsul direct, fără dispatch către /error.
 */
@WebMvcTest({AuthController.class, AdminController.class})
@Import({WebSecurityConfig.class, AuthEntryPointJwt.class})
class AuthErrorResponseTest {

    private static final String VALID_SIGNUP = """
            {"username":"irina","email":"irina@example.com","password":"Str0ng@Pass","confirmPassword":"Str0ng@Pass"}""";

    @Autowired
    MockMvc mvc;

    @MockBean
    AuthService authService;
    @MockBean
    AuthenticationManager authenticationManager;
    // cerute de AuthTokenFilter / WebSecurityConfig
    @MockBean
    UserDetailsServiceImpl userDetailsService;
    @MockBean
    JwtUtils jwtUtils;

    @Test
    void signup_duplicateUsername_returns409() throws Exception {
        willThrow(new UserAlreadyExistsException("Username is already taken"))
                .given(authService).registerUser(any());

        mvc.perform(post("/auth/signup").contentType(APPLICATION_JSON).content(VALID_SIGNUP))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Username is already taken"));
    }

    @Test
    void signup_invalidEmail_returns400_withFieldName() throws Exception {
        String body = VALID_SIGNUP.replace("irina@example.com", "not-an-email");

        mvc.perform(post("/auth/signup").contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void signup_malformedJson_returns400_asProblemDetail() throws Exception {
        // vine din ResponseEntityExceptionHandler (HttpMessageNotReadableException), nu din formatul lui Boot
        mvc.perform(post("/auth/signup").contentType(APPLICATION_JSON).content("{\"username\":"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON));
    }

    @Test
    void signin_badCredentials_returns401_withGenericMessage() throws Exception {
        given(authenticationManager.authenticate(any())).willThrow(new BadCredentialsException("Bad credentials"));

        mvc.perform(post("/auth/signin").contentType(APPLICATION_JSON)
                        .content("{\"username\":\"irina\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid username or password"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void admin_changeRoles_unknownUser_returns404_not401() throws Exception {
        willThrow(new UserNotFoundException("User not found: ghost"))
                .given(authService).changeRoles(eq("ghost"), anySet());

        mvc.perform(put("/auth/admin/users/ghost/roles").contentType(APPLICATION_JSON)
                        .content("{\"roles\":[\"ROLE_ADMIN\"]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("User not found: ghost"));
    }

    @Test
    @WithMockUser(roles = "USER")
    void user_onAdminEndpoint_staysForbidden_notSwallowedAs500() throws Exception {
        mvc.perform(put("/auth/admin/users/ghost/roles").contentType(APPLICATION_JSON)
                        .content("{\"roles\":[\"ROLE_ADMIN\"]}"))
                .andExpect(status().isForbidden());
    }
}
