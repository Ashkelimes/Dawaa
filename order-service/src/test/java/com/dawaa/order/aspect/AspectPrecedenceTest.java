package com.dawaa.order.aspect;

import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.client.PrescriptionClient;
import com.dawaa.order.dto.Classification;
import com.dawaa.order.dto.CoverageResponse;
import com.dawaa.order.dto.DrugDto;
import com.dawaa.order.repository.CartItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AspectPrecedenceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CartItemRepository cartItemRepository;

    @MockitoBean
    private CatalogClient catalogClient;

    @MockitoBean
    private PrescriptionClient prescriptionClient;

    @BeforeEach
    void setUp() {
        cartItemRepository.deleteAll();
        when(catalogClient.getDrug(5L)).thenReturn(new DrugDto(5L, "Tramadol", "Pain relief",
                new BigDecimal("150.00"), Classification.CONTROLLED, 20, 100));
        when(prescriptionClient.coverage(any(), any())).thenReturn(new CoverageResponse(true));
    }

    @Test
    void roleThenPrescriptionThenDispensingLimit() throws Exception {
        String trace = mockMvc.perform(post("/cart/items").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"drugId\":5,\"qty\":1}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader("X-Aspect-Trace");

        int role = trace.indexOf("RoleAuthorization: passed");
        int prescription = trace.indexOf("Prescription: passed");
        int limit = trace.indexOf("DispensingLimit: passed");
        assertThat(role).isGreaterThanOrEqualTo(0);
        assertThat(prescription).isGreaterThan(role);
        assertThat(limit).isGreaterThan(prescription);
    }

    @Test
    void wrongRoleStopsBeforeAnyRemoteCall() throws Exception {
        mockMvc.perform(post("/cart/items").header("X-User-Id", "7").header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"drugId\":5,\"qty\":1}"))
                .andExpect(status().isForbidden());

        verify(catalogClient, never()).getDrug(any());
        verify(prescriptionClient, never()).coverage(any(), any());
    }
}
