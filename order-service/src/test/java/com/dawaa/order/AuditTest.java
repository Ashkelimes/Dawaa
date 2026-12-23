package com.dawaa.order;

import com.dawaa.common.annotation.Role;
import com.dawaa.common.audit.AuditRecord;
import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.client.PaymentGatewayClient;
import com.dawaa.order.client.PrescriptionClient;
import com.dawaa.order.dto.ChargeResponse;
import com.dawaa.order.dto.Classification;
import com.dawaa.order.dto.DrugDto;
import com.dawaa.order.model.CartItem;
import com.dawaa.order.repository.AuditRecordRepository;
import com.dawaa.order.repository.CartItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuditTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private AuditRecordRepository auditRecordRepository;

    @MockitoBean
    private CatalogClient catalogClient;

    @MockitoBean
    private PrescriptionClient prescriptionClient;

    @MockitoBean
    private PaymentGatewayClient paymentGatewayClient;

    @BeforeEach
    void setUp() {
        cartItemRepository.deleteAll();
        when(catalogClient.getDrug(1L)).thenReturn(new DrugDto(1L, "Panadol", "Pain relief",
                new BigDecimal("35.00"), Classification.OTC, null, 100));
        cartItemRepository.save(new CartItem(7L, 1L, "Panadol", 1, new BigDecimal("35.00")));
    }

    @Test
    void successfulCheckoutIsAudited() throws Exception {
        when(paymentGatewayClient.charge(any())).thenReturn(new ChargeResponse(true, "TX-1"));
        int before = auditRecordRepository.findAllByOrderByTimestampDesc().size();

        checkout()
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Aspect-Trace", containsString("ComplianceAudit: recorded")));

        assertThat(auditRecordRepository.findAllByOrderByTimestampDesc()).hasSize(before + 1);
        AuditRecord record = auditRecordRepository.findAllByOrderByTimestampDesc().get(0);
        assertThat(record.getActor()).isEqualTo("7");
        assertThat(record.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(record.getAction()).isEqualTo("DISPENSE");
        assertThat(record.getTarget()).startsWith("Order ORD-");
    }

    @Test
    void failedCheckoutIsNotAudited() throws Exception {
        when(paymentGatewayClient.charge(any())).thenReturn(new ChargeResponse(false, null));
        int before = auditRecordRepository.findAllByOrderByTimestampDesc().size();

        checkout().andExpect(status().isPaymentRequired());

        assertThat(auditRecordRepository.findAllByOrderByTimestampDesc()).hasSize(before);
    }

    @Test
    void adminCanReadAndFilterTheAuditLog() throws Exception {
        when(paymentGatewayClient.charge(any())).thenReturn(new ChargeResponse(true, "TX-1"));
        checkout().andExpect(status().isCreated());
        String today = LocalDate.now().toString();

        mockMvc.perform(get("/audit").param("from", today).param("to", today).param("action", "DISPENSE")
                        .header("X-User-Id", "1").header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("DISPENSE"));

        mockMvc.perform(get("/audit").param("action", "APPROVE")
                        .header("X-User-Id", "1").header("X-User-Role", "ADMIN"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void customerCannotReadTheAuditLog() throws Exception {
        mockMvc.perform(get("/audit").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());
    }

    private ResultActions checkout() throws Exception {
        return mockMvc.perform(post("/checkout").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"address\":\"Cairo\"}"));
    }
}
