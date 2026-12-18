package com.dawaa.order.aspect;

import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.client.PrescriptionClient;
import com.dawaa.order.dto.Classification;
import com.dawaa.order.dto.DrugDto;
import com.dawaa.order.repository.CartItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "dawaa.regulation.prescription.enabled=false",
        "dawaa.regulation.dispensing-limit.enabled=false",
        "dawaa.payment-retry.enabled=false",
        "dawaa.stock-compensation.enabled=false"
})
@AutoConfigureMockMvc
class RegulationSwitchTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationContext context;

    @Autowired
    private CartItemRepository cartItemRepository;

    @MockitoBean
    private CatalogClient catalogClient;

    @MockitoBean
    private PrescriptionClient prescriptionClient;

    @BeforeEach
    void setUp() {
        cartItemRepository.deleteAll();
        when(catalogClient.getDrug(3L)).thenReturn(new DrugDto(3L, "Augmentin", "Antibiotics",
                new BigDecimal("120.00"), Classification.PRESCRIPTION_ONLY, null, 100));
    }

    @Test
    void switchedOffAspectsAreNotCreated() {
        assertThat(context.getBeansOfType(PrescriptionAspect.class)).isEmpty();
        assertThat(context.getBeansOfType(DispensingLimitAspect.class)).isEmpty();
        assertThat(context.getBeansOfType(PaymentRetryAspect.class)).isEmpty();
        assertThat(context.getBeansOfType(StockCompensationAspect.class)).isEmpty();
    }

    @Test
    void prescriptionDrugIsAddedWhenSwitchIsOff() throws Exception {
        mockMvc.perform(post("/cart/items").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"drugId\":3,\"qty\":1}"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Aspect-Trace", not(containsString("Prescription"))))
                .andExpect(header().string("X-Aspect-Trace", not(containsString("DispensingLimit"))));

        verify(prescriptionClient, never()).coverage(any(), any());
    }
}
