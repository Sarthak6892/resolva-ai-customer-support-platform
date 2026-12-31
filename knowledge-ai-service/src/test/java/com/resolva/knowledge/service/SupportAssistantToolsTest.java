package com.resolva.knowledge.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SupportAssistantToolsTest {

    @Mock
    private SupportServiceClient supportServiceClient;

    private SupportAssistantTools tools;

    @BeforeEach
    void setUp() {
        tools = new SupportAssistantTools(supportServiceClient);
    }

    @Test
    void getOrderStatusReturnsFilteredOrderSummary() {
        when(supportServiceClient.getOrderByNumber("ORD-1001")).thenReturn(Map.of(
                "orderNumber", "ORD-1001",
                "status", "SHIPPED",
                "estimatedDelivery", "2026-12-31T00:00:00Z",
                "totalAmount", 129.99
        ));

        Object result = tools.getOrderStatus("ord-1001");

        assertThat(result).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) result;
        assertThat(map).containsEntry("orderNumber", "ORD-1001")
                .containsEntry("status", "SHIPPED")
                .containsEntry("estimatedDelivery", "2026-12-31T00:00:00Z");
        verify(supportServiceClient).getOrderByNumber("ORD-1001");
    }

    @Test
    void getOrderStatusRejectsInvalidOrderFormat() {
        Object result = tools.getOrderStatus("DROP TABLE orders;--");

        assertThat(result).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) result;
        assertThat(map).containsKey("error");
        verifyNoInteractions(supportServiceClient);
    }

    @Test
    void getTicketStatusValidatesUuidFormat() {
        Object invalid = tools.getTicketStatus("not-a-uuid");
        assertThat(invalid).isInstanceOf(Map.class);
        verifyNoInteractions(supportServiceClient);

        UUID id = UUID.randomUUID();
        when(supportServiceClient.getTicketById(id.toString())).thenReturn(Map.of("id", id.toString(), "status", "OPEN"));
        Object valid = tools.getTicketStatus(id.toString());
        assertThat(valid).isInstanceOf(Map.class);
        verify(supportServiceClient).getTicketById(id.toString());
    }
}
