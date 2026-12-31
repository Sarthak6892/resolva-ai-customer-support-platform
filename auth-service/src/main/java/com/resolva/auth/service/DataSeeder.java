package com.resolva.auth.service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Override
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            return;
        }
        seedUser(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                "Resolva Admin",
                "admin@resolva.io",
                "Admin@123",
                "ADMIN"
        );
        seedUser(
                UUID.fromString("22222222-2222-2222-2222-222222222222"),
                "Alex Support Agent",
                "agent@resolva.io",
                "Agent@123",
                "SUPPORT_AGENT"
        );
        seedUser(
                UUID.fromString("33333333-3333-3333-3333-333333333333"),
                "Jordan Customer",
                "customer@resolva.io",
                "Customer@123",
                "CUSTOMER"
        );
        log.info("Auth seed check completed");
    }

    private void seedUser(UUID id, String name, String email, String rawPassword, String role) {
        Timestamp now = Timestamp.from(Instant.now());
        jdbcTemplate.update("""
                INSERT INTO users (id, name, email, password, role, enabled, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, true, ?, ?)
                ON CONFLICT (email) DO NOTHING
                """,
                id,
                name,
                email,
                passwordEncoder.encode(rawPassword),
                role,
                now,
                now
        );
    }
}
