package com.travelguard.service;
import com.travelguard.model.ERole;
import com.travelguard.model.Role;
import com.travelguard.model.User;
import com.travelguard.payload.request.SignupRequest;
import com.travelguard.repository.RoleRepository;
import com.travelguard.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)   // only Mockito, without spring context: run in milliseconds
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock PasswordEncoder passwordEncoder;

    @InjectMocks
    AuthService authService;

    @Test
    void register_alwaysAssignsUserRole_andHashesPassword() {
        var request = new SignupRequest("eve", "eve@test.com", "Str0ng@Pass", "Str0ng@Pass");
        given(passwordEncoder.encode("Str0ng@Pass")).willReturn("hashed");
        given(roleRepository.findByName(ERole.ROLE_USER))
                .willReturn(Optional.of(new Role(ERole.ROLE_USER)));
        // existsByUsername / existsByEmail return implicit false

        authService.registerUser(request);

        // capture user send on save(), check and continue what contains
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getRoles())
                .extracting(Role::getName)
                .containsExactly(ERole.ROLE_USER);
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed");
    }
}