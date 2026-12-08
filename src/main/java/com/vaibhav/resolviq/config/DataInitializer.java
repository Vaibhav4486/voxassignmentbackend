package com.vaibhav.resolviq.config;

import com.vaibhav.resolviq.entity.User;
import com.vaibhav.resolviq.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.manager.name:Admin Manager}")
    private String name;
    @Value("${app.bootstrap.manager.email:admin@deskpilot.dev}")
    private String email;
    @Value("${app.bootstrap.manager.password:Admin@123}")
    private String password;

   @Override
public void run(String... args) {
    // If the bootstrap email already exists (e.g. registered via signup form as EMPLOYEE),
    // upgrade it to MANAGER so the admin credentials always work.
    userRepository.findByEmail(email).ifPresentOrElse(existing -> {
        if (!"MANAGER".equals(existing.getRole())) {
            existing.setRole("MANAGER");
            existing.setActive(true);
            userRepository.save(existing);
            log.warn("Upgraded existing user {} to MANAGER role", email);
        }
    }, () -> {
        // No user with this email — create the bootstrap manager
        // (skip only if another manager already exists AND it's not a fresh DB)
        userRepository.save(User.builder()
                .name(name)
                .email(email)
                .password(passwordEncoder.encode(password))
                .role("MANAGER")
                .active(true)
                .build());
        log.warn("Bootstrap manager created: {} — change the password in application.properties", email);
    });
}
}