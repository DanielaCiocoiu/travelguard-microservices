package com.travelguard.service;

import com.travelguard.model.ERole;
import com.travelguard.model.Role;
import com.travelguard.model.User;
import com.travelguard.repository.RoleRepository;
import com.travelguard.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class DataSeeder implements ApplicationRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username:}") private String adminUsername;
    @Value("${app.admin.password:}") private String adminPassword;
    @Value("${app.admin.email:}")    private String adminEmail;

    public DataSeeder(RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        // 1. roles: idempotent, create only if not exists
        for (ERole r : ERole.values()) {
            if (roleRepository.findByName(r).isEmpty()) {
                roleRepository.save(new Role(r));
            }
        }
        // 2. admin: only if configured in env and doesn't already exist
        if (!adminUsername.isBlank() && !userRepository.existsByUsername(adminUsername)) {
            User admin = new User(adminUsername, adminEmail, passwordEncoder.encode(adminPassword));
            admin.setRoles(Set.of(roleRepository.findByName(ERole.ROLE_ADMIN).orElseThrow()));
            userRepository.save(admin);
        }
    }
}