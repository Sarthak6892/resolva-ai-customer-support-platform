package com.resolva.support.service;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private static final UUID DEMO_CUSTOMER_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID DEMO_AGENT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final JdbcTemplate jdbcTemplate;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Override
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            return;
        }
        Instant now = Instant.now();

        seedOrder("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaa1001", "ORD-1001", "129.99", "SHIPPED",
                now.plus(3, ChronoUnit.DAYS), now.minus(2, ChronoUnit.DAYS));
        seedOrder("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaa1002", "ORD-1002", "49.50", "DELIVERED",
                now.minus(4, ChronoUnit.DAYS), now.minus(10, ChronoUnit.DAYS));
        seedOrder("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaa1003", "ORD-1003", "299.00", "PROCESSING",
                now.plus(6, ChronoUnit.DAYS), now.minus(1, ChronoUnit.DAYS));
        seedOrder("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaa1004", "ORD-1004", "74.25", "CANCELLED",
                null, now.minus(15, ChronoUnit.DAYS));

        UUID ticket1Id = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb2001");
        UUID ticket2Id = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbb2002");

        jdbcTemplate.update("""
                INSERT INTO tickets (id, customer_id, assigned_agent_id, title, description, category, priority, status, created_at, updated_at)
                VALUES (?, ?, NULL, ?, ?, 'DELIVERY', 'MEDIUM', 'OPEN', ?, ?)
                ON CONFLICT (id) DO NOTHING
                """,
                ticket1Id,
                DEMO_CUSTOMER_ID,
                "Delivery update for ORD-1001",
                "Could you confirm the expected delivery window for my shipped order ORD-1001?",
                Timestamp.from(now.minus(1, ChronoUnit.DAYS)),
                Timestamp.from(now.minus(1, ChronoUnit.DAYS))
        );

        jdbcTemplate.update("""
                INSERT INTO tickets (id, customer_id, assigned_agent_id, title, description, category, priority, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, 'REFUND', 'HIGH', 'ASSIGNED', ?, ?)
                ON CONFLICT (id) DO NOTHING
                """,
                ticket2Id,
                DEMO_CUSTOMER_ID,
                DEMO_AGENT_ID,
                "Refund inquiry for cancelled order ORD-1004",
                "My order ORD-1004 was cancelled before shipping. When will the refund of $74.25 appear on my card?",
                Timestamp.from(now.minus(2, ChronoUnit.DAYS)),
                Timestamp.from(now.minus(12, ChronoUnit.HOURS))
        );

        jdbcTemplate.update("""
                INSERT INTO ticket_messages (id, ticket_id, sender_id, sender_type, message, created_at)
                VALUES (?, ?, ?, 'SUPPORT_AGENT', ?, ?)
                ON CONFLICT (id) DO NOTHING
                """,
                UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccc3001"),
                ticket2Id,
                DEMO_AGENT_ID,
                "Hi Jordan, I am checking the refund settlement timeline for ORD-1004 and will update you shortly.",
                Timestamp.from(now.minus(10, ChronoUnit.HOURS))
        );

        log.info("Support seed check completed");
    }

    private void seedOrder(String id, String orderNumber, String amount, String status,
                           Instant estimatedDelivery, Instant createdAt) {
        jdbcTemplate.update("""
                INSERT INTO orders (id, customer_id, order_number, total_amount, status, estimated_delivery, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (order_number) DO NOTHING
                """,
                UUID.fromString(id),
                DEMO_CUSTOMER_ID,
                orderNumber,
                new BigDecimal(amount),
                status,
                estimatedDelivery != null ? Timestamp.from(estimatedDelivery) : null,
                Timestamp.from(createdAt)
        );
    }
}
