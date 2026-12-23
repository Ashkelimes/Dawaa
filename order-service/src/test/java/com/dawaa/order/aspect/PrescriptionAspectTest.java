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
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PrescriptionAspectTest {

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
        when(catalogClient.getDrug(1L)).thenReturn(new DrugDto(1L, "Panadol", "Pain relief",
                new BigDecimal("35.00"), Classification.OTC, null, 100));
        when(catalogClient.getDrug(3L)).thenReturn(new DrugDto(3L, "Augmentin", "Antibiotics",
                new BigDecimal("120.00"), Classification.PRESCRIPTION_ONLY, null, 100));
        when(catalogClient.getDrug(5L)).thenReturn(new DrugDto(5L, "Tramadol", "Pain relief",
                new BigDecimal("150.00"), Classification.CONTROLLED, 20, 100));
    }

    @Test
    void otcDrugNeedsNoPrescription() throws Exception {
        addToCart(1L, 1)
                .andExpect(status().isOk())
                .andExpect(header().string("X-Aspect-Trace", containsString("Prescription: passed")));

        verify(prescriptionClient, never()).coverage(any(), any());
    }

    @Test
    void prescriptionDrugWithoutCoverageIsBlocked() throws Exception {
        when(prescriptionClient.coverage(7L, 3L)).thenReturn(new CoverageResponse(false));

        addToCart(3L, 1)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("NO_PRESCRIPTION"))
                .andExpect(header().string("X-Aspect-Trace", containsString("Prescription: blocked")));

        assertThat(cartItemRepository.findByCustomerId(7L)).isEmpty();
    }

    @Test
    void prescriptionDrugWithCoverageIsAdded() throws Exception {
        when(prescriptionClient.coverage(7L, 3L)).thenReturn(new CoverageResponse(true));

        addToCart(3L, 1)
                .andExpect(status().isOk())
                .andExpect(header().string("X-Aspect-Trace", containsString("Prescription: passed")));
    }

    @Test
    void controlledDrugWithoutCoverageIsBlocked() throws Exception {
        when(prescriptionClient.coverage(7L, 5L)).thenReturn(new CoverageResponse(false));

        addToCart(5L, 1)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("NO_PRESCRIPTION"));
    }

    private ResultActions addToCart(Long drugId, int qty) throws Exception {
        return mockMvc.perform(post("/cart/items").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"drugId\":" + drugId + ",\"qty\":" + qty + "}"));
    }
}
