package com.mentoring.service;

import com.mentoring.model.ERole;
import com.mentoring.model.Role;
import com.mentoring.model.User;
import com.mentoring.payload.request.SignupRequest;
import com.mentoring.repository.RoleRepository;
import com.mentoring.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;


    public AuthService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public void registerUser(SignupRequest signUpRequest) {
        if (userRepository.existsByUsername(signUpRequest.username())) {
            throw new RuntimeException("Error: Username is already taken!");
        }
        if (userRepository.existsByEmail(signUpRequest.email())) {
            throw new RuntimeException("Error: Email is already taken!");
        }

        User user = new User(signUpRequest.username(),
                signUpRequest.email(),
                passwordEncoder.encode(signUpRequest.password()));

        user.setRoles(Set.of(findRole(ERole.ROLE_USER)));   // the server decide the role, not the client
        userRepository.save(user);
    }

    // called from AdminController
    public void changeRoles(String username, Set<ERole> newRoles) {
        var user = userRepository.findByUsername(username)

                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        user.setRoles(newRoles.stream().map(this::findRole).collect(Collectors.toSet()));
        userRepository.save(user);
    }

    private Role findRole(ERole name) {
        return roleRepository.findByName(name)
                .orElseThrow(() -> new IllegalStateException("Role not seeded: " + name));
    }
}

