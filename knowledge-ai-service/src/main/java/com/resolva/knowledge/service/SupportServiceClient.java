package com.resolva.knowledge.service;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Component
@RequiredArgsConstructor
public class SupportServiceClient {

    private final RestClient supportRestClient;

    public Object getOrderByNumber(String orderNumber) {
        String bearer = extractBearerToken();
        try {
            return supportRestClient.get()
                    .uri("/api/orders/{orderNumber}", orderNumber)
                    .header(HttpHeaders.AUTHORIZATION, bearer)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (RestClientResponseException ex) {
            log.warn("Support order lookup failed orderNumber={} status={}", orderNumber, ex.getStatusCode().value());
            return Map.of("error", "Order lookup failed", "status", ex.getStatusCode().value());
        } catch (Exception ex) {
            log.error("Support service unreachable during order lookup: {}", ex.getMessage());
            return Map.of("error", "Support service is temporarily unavailable");
        }
    }

    public Object getTicketById(String ticketId) {
        String bearer = extractBearerToken();
        try {
            return supportRestClient.get()
                    .uri("/api/tickets/{id}", ticketId)
                    .header(HttpHeaders.AUTHORIZATION, bearer)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (RestClientResponseException ex) {
            log.warn("Support ticket lookup failed ticketId={} status={}", ticketId, ex.getStatusCode().value());
            return Map.of("error", "Ticket lookup failed", "status", ex.getStatusCode().value());
        } catch (Exception ex) {
            log.error("Support service unreachable during ticket lookup: {}", ex.getMessage());
            return Map.of("error", "Support service is temporarily unavailable");
        }
    }

    public Object getCustomerTickets() {
        String bearer = extractBearerToken();
        try {
            return supportRestClient.get()
                    .uri("/api/tickets?page=0&size=10")
                    .header(HttpHeaders.AUTHORIZATION, bearer)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (RestClientResponseException ex) {
            log.warn("Support tickets list failed status={}", ex.getStatusCode().value());
            return Map.of("error", "Unable to retrieve tickets", "status", ex.getStatusCode().value());
        } catch (Exception ex) {
            log.error("Support service unreachable during tickets list: {}", ex.getMessage());
            return Map.of("error", "Support service is temporarily unavailable");
        }
    }

    private String extractBearerToken() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            return "Bearer " + jwtAuth.getToken().getTokenValue();
        }
        throw new IllegalStateException("Authenticated JWT token is required to call support-service");
    }
}
