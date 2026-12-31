package com.resolva.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.resolva.gateway.config.CorrelationIdFilter;
import com.resolva.gateway.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import reactor.core.publisher.Mono;

class ApiGatewayApplicationTests {

    @Test
    void securityConfigRejectsShortJwtSecret() {
        SecurityConfig config = new SecurityConfig();
        assertThatThrownBy(() -> config.reactiveJwtDecoder("too-short-secret", "https://auth.resolva.io"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    void securityConfigCreatesDecoderWithValidSecret() {
        SecurityConfig config = new SecurityConfig();
        ReactiveJwtDecoder decoder = config.reactiveJwtDecoder(
                "change-this-to-a-secure-random-secret-at-least-32-characters-long",
                "https://auth.resolva.io");
        assertThat(decoder).isNotNull();
    }

    @Test
    void correlationIdFilterGeneratesHeaderWhenMissing() {
        CorrelationIdFilter filter = new CorrelationIdFilter();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/tickets").build());

        filter.filter(exchange, ex -> Mono.empty()).block();

        String header = exchange.getResponse().getHeaders().getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER);
        assertThat(header).isNotBlank();
    }

    @Test
    void correlationIdFilterPreservesExistingHeader() {
        CorrelationIdFilter filter = new CorrelationIdFilter();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/tickets")
                        .header(CorrelationIdFilter.CORRELATION_ID_HEADER, "req-12345")
                        .build());

        filter.filter(exchange, ex -> Mono.empty()).block();

        assertThat(exchange.getResponse().getHeaders().getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER))
                .isEqualTo("req-12345");
    }
}
