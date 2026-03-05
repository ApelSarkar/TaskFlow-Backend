package com.taskmanager.config;

import com.taskmanager.entity.User;
import com.taskmanager.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUsers();
    }

    private void seedUsers() {
        createUserIfNotExists("Manager One", "manager@taskflow.com", "01700000002", User.Role.MANAGER);
        createUserIfNotExists("User One",    "user1@taskflow.com",   "01700000003", User.Role.USER);
        createUserIfNotExists("User Two",    "user2@taskflow.com",   "01700000004", User.Role.USER);
        log.info("✅ Seed data loaded successfully");
    }

    private void createUserIfNotExists(String name, String email, String mobile, User.Role role) {
        if (!userRepository.existsByEmail(email)) {
            User user = User.builder()
                    .name(name)
                    .email(email)
                    .mobile(mobile)
                    .password(passwordEncoder.encode("password123"))
                    .role(role)
                    .active(true)
                    .build();
            userRepository.save(user);
            log.info("Created user: {} ({})", email, role);
        }
    }
}