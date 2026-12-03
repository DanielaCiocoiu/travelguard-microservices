package com.mentoring;

import com.mentoring.AuthApplication;
import com.mentoring.model.ERole;
import com.mentoring.model.Role;
import com.mentoring.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;


import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(classes = AuthApplication.class)
class AuthApplicationTests {

    // static: one container for all tests, not one per test method
    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    //send the container URL (port aleatory) to Spring before start the context
    @DynamicPropertySource
    static void mongoProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
    }

    @Autowired MockMvc mvc;
    @Autowired UserRepository userRepository;


    @Test
    void signup_ignoresRequestedAdminRole() throws Exception {
        mvc.perform(post("/auth/signup").contentType(APPLICATION_JSON).content("""
                {"username":"eve","email":"eve@test.com",
                 "password":"Str0ng@Pass","confirmPassword":"Str0ng@Pass",
                 "role":["admin"]}"""))
                .andExpect(status().isCreated());

        var roles = userRepository.findByUsername("eve").orElseThrow().getRoles();
        assertThat(roles).extracting(Role::getName).containsExactly(ERole.ROLE_USER);
    }

    @Test
    @WithMockUser(roles = "USER")
    void changeRoles_forbiddenForUser() throws Exception {
        mvc.perform(put("/auth/admin/users/eve/roles").contentType(APPLICATION_JSON)
                        .content("""
                {"roles":["ROLE_ADMIN"]}"""))
                .andExpect(status().isForbidden());
    }

}
