package com.finance.finance_dashboard.config;

import com.finance.finance_dashboard.model.Role;
import com.finance.finance_dashboard.model.User;
import com.finance.finance_dashboard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Seeds a local-development admin account so the assignment can be verified
 * without exposing public registration as an admin-creation mechanism.
 */
@Configuration
@RequiredArgsConstructor
public class DefaultAdminSeeder {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public CommandLineRunner seedDefaultAdmin() {
        return args -> {
            String username = "admin";
            if (!userRepository.existsByUsername(username)) {
                userRepository.save(User.builder()
                        .username(username)
                        .password(passwordEncoder.encode("adminpass"))
                        .role(Role.ADMIN)
                        .enabled(true)
                        .build());
            }
        };
    }
}

