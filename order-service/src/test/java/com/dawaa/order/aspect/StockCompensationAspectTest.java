package com.dawaa.order.aspect;

import com.dawaa.common.exception.DawaaException;
import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.client.PaymentGatewayClient;
import com.dawaa.order.client.PrescriptionClient;
import com.dawaa.order.dto.ChargeResponse;
import com.dawaa.order.dto.Classification;
import com.dawaa.order.dto.CoverageResponse;
import com.dawaa.order.dto.DrugDto;
import com.dawaa.order.dto.ReleaseRequest;
import com.dawaa.order.dto.ReserveRequest;
import com.dawaa.order.model.CartItem;
import com.dawaa.order.repository.CartItemRepository;
import com.dawaa.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class StockCompensationAspectTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @MockitoBean
    private CatalogClient catalogClient;

    @MockitoBean
    private PrescriptionClient prescriptionClient;

    @MockitoBean
    private PaymentGatewayClient paymentGatewayClient;

    @BeforeEach
    void setUp() {
        cartItemRepository.deleteAll();
        orderRepository.deleteAll();
        when(catalogClient.getDrug(3L)).thenReturn(new DrugDto(3L, "Augmentin", "Antibiotics",
                new BigDecimal("120.00"), Classification.PRESCRIPTION_ONLY, null, 100));
        when(prescriptionClient.coverage(any(), any())).thenReturn(new CoverageResponse(true));
        cartItemRepository.save(new CartItem(7L, 3L, "Augmentin", 2, new BigDecimal("120.00")));
    }

    @Test
    void failedPaymentReleasesTheReservedStock() throws Exception {
        when(paymentGatewayClient.charge(any())).thenReturn(new ChargeResponse(false, null));

        checkout()
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.reason").value("PAYMENT_FAILED"))
                .andExpect(header().string("X-Aspect-Trace", containsString("StockCompensation: released")));

        ArgumentCaptor<ReserveRequest> reserved = ArgumentCaptor.forClass(ReserveRequest.class);
        ArgumentCaptor<ReleaseRequest> released = ArgumentCaptor.forClass(ReleaseRequest.class);
        verify(catalogClient).reserveStock(reserved.capture());
        verify(catalogClient).releaseStock(released.capture());
        assertThat(released.getValue().orderRef()).isEqualTo(reserved.getValue().orderRef());
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void failedReservationReleasesNothing() throws Exception {
        doThrow(new DawaaException("NO_STOCK", "Not enough stock", HttpStatus.CONFLICT))
                .when(catalogClient).reserveStock(any());

        checkout()
                .andExpect(status().isConflict())
                .andExpect(header().string("X-Aspect-Trace", containsString("StockCompensation: nothing reserved")));

        verify(catalogClient, never()).releaseStock(any());
    }

    @Test
    void blockedByPrescriptionReleasesNothing() throws Exception {
        when(prescriptionClient.coverage(7L, 3L)).thenReturn(new CoverageResponse(false));

        checkout().andExpect(status().isForbidden());

        verify(catalogClient, never()).reserveStock(any());
        verify(catalogClient, never()).releaseStock(any());
    }

    @Test
    void failingReleaseDoesNotHideThePaymentError() throws Exception {
        when(paymentGatewayClient.charge(any())).thenReturn(new ChargeResponse(false, null));
        doThrow(new RuntimeException("catalog down")).when(catalogClient).releaseStock(any());

        checkout()
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.reason").value("PAYMENT_FAILED"))
                .andExpect(header().string("X-Aspect-Trace", containsString("StockCompensation: release failed")));
    }

    @Test
    void successfulCheckoutReleasesNothing() throws Exception {
        when(paymentGatewayClient.charge(any())).thenReturn(new ChargeResponse(true, "TX-1"));

        checkout().andExpect(status().isCreated());

        verify(catalogClient, never()).releaseStock(any());
    }

    private ResultActions checkout() throws Exception {
        return mockMvc.perform(post("/checkout").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"address\":\"Cairo\"}"));
    }
}
