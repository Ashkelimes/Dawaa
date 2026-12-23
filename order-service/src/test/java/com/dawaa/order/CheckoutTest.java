package com.dawaa.order;

import com.dawaa.common.exception.DawaaException;
import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.client.PaymentGatewayClient;
import com.dawaa.order.client.PrescriptionClient;
import com.dawaa.order.dto.ChargeResponse;
import com.dawaa.order.dto.Classification;
import com.dawaa.order.dto.CoverageResponse;
import com.dawaa.order.dto.DrugDto;
import com.dawaa.order.dto.ReserveRequest;
import com.dawaa.order.model.CartItem;
import com.dawaa.order.model.Order;
import com.dawaa.order.repository.CartItemRepository;
import com.dawaa.order.repository.OrderRepository;
import com.dawaa.order.service.CheckoutService;
import com.dawaa.order.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.List;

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
class CheckoutTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CheckoutService checkoutService;

    @Autowired
    private PaymentService paymentService;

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
        when(catalogClient.getDrug(1L)).thenReturn(new DrugDto(1L, "Panadol", "Pain relief",
                new BigDecimal("35.00"), Classification.OTC, null, 100));
        when(catalogClient.getDrug(3L)).thenReturn(new DrugDto(3L, "Augmentin", "Antibiotics",
                new BigDecimal("120.00"), Classification.PRESCRIPTION_ONLY, null, 100));
        when(catalogClient.getDrug(5L)).thenReturn(new DrugDto(5L, "Tramadol", "Pain relief",
                new BigDecimal("150.00"), Classification.CONTROLLED, 20, 100));
        when(prescriptionClient.coverage(any(), any())).thenReturn(new CoverageResponse(true));
        when(paymentGatewayClient.charge(any())).thenReturn(new ChargeResponse(true, "TX-42"));
    }

    @Test
    void checkoutServiceAndPaymentServiceAreSeparateProxiedBeans() {
        assertThat(AopUtils.isAopProxy(checkoutService)).isTrue();
        assertThat(AopUtils.isAopProxy(paymentService)).isTrue();
        assertThat((Object) checkoutService).isNotSameAs(paymentService);
    }

    @Test
    void successfulCheckoutSavesOrderAndClearsCart() throws Exception {
        putInCart(1L, "Panadol", 2, "35.00");
        putInCart(3L, "Augmentin", 1, "120.00");

        checkout("12 Nile St, Cairo")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderRef").exists())
                .andExpect(jsonPath("$.totalAmount").value(190.00))
                .andExpect(jsonPath("$.paymentRef").value("TX-42"))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(header().string("X-Aspect-Trace", containsString("RoleAuthorization: passed")))
                .andExpect(header().string("X-Aspect-Trace", containsString("Prescription: passed")))
                .andExpect(header().string("X-Aspect-Trace", containsString("DispensingLimit: passed")))
                .andExpect(header().string("X-Aspect-Trace", containsString("PaymentRetry: passed")));

        List<Order> orders = orderRepository.findByCustomerIdOrderByCreatedAtDesc(7L);
        assertThat(orders).hasSize(1);
        assertThat(orders.get(0).getDeliveryAddress()).isEqualTo("12 Nile St, Cairo");
        assertThat(cartItemRepository.findByCustomerId(7L)).isEmpty();

        ArgumentCaptor<ReserveRequest> reserve = ArgumentCaptor.forClass(ReserveRequest.class);
        verify(catalogClient).reserveStock(reserve.capture());
        assertThat(reserve.getValue().orderRef()).isEqualTo(orders.get(0).getOrderRef());
        assertThat(reserve.getValue().items()).hasSize(2);
    }

    @Test
    void emptyCartIsRefused() throws Exception {
        checkout("Cairo")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reason").value("EMPTY_CART"));

        verify(catalogClient, never()).reserveStock(any());
    }

    @Test
    void missingAddressIsRefused() throws Exception {
        putInCart(1L, "Panadol", 1, "35.00");

        checkout(" ")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.reason").value("INVALID_INPUT"));
    }

    @Test
    void notEnoughStockMeansNoPaymentAndNoOrder() throws Exception {
        putInCart(1L, "Panadol", 2, "35.00");
        doThrow(new DawaaException("NO_STOCK", "Not enough stock for Panadol: available 1", HttpStatus.CONFLICT))
                .when(catalogClient).reserveStock(any());

        checkout("Cairo")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.reason").value("NO_STOCK"))
                .andExpect(jsonPath("$.message").value("Not enough stock for Panadol: available 1"));

        verify(paymentGatewayClient, never()).charge(any());
        assertThat(orderRepository.count()).isZero();
        assertThat(cartItemRepository.findByCustomerId(7L)).hasSize(1);
    }

    @Test
    void failedPaymentMeansNoOrderAndCartIsKept() throws Exception {
        putInCart(1L, "Panadol", 2, "35.00");
        when(paymentGatewayClient.charge(any())).thenReturn(new ChargeResponse(false, null));

        checkout("Cairo")
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.reason").value("PAYMENT_FAILED"))
                .andExpect(header().string("X-Aspect-Trace", containsString("PaymentRetry: failed after 3 attempts")));

        assertThat(orderRepository.count()).isZero();
        assertThat(cartItemRepository.findByCustomerId(7L)).hasSize(1);
    }

    @Test
    void expiredPrescriptionIsCaughtAtCheckout() throws Exception {
        putInCart(3L, "Augmentin", 1, "120.00");
        when(prescriptionClient.coverage(7L, 3L)).thenReturn(new CoverageResponse(false));

        checkout("Cairo")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("NO_PRESCRIPTION"));

        verify(catalogClient, never()).reserveStock(any());
    }

    @Test
    void dispensingLimitIsCheckedAgainAtCheckout() throws Exception {
        putInCart(5L, "Tramadol", 21, "150.00");

        checkout("Cairo")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.reason").value("LIMIT_REACHED"));

        verify(catalogClient, never()).reserveStock(any());
    }

    @Test
    void ordersCountTowardsTheDispensingLimit() throws Exception {
        putInCart(5L, "Tramadol", 15, "150.00");
        checkout("Cairo").andExpect(status().isCreated());

        putInCart(5L, "Tramadol", 6, "150.00");
        checkout("Cairo")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.reason").value("LIMIT_REACHED"));
    }

    private void putInCart(Long drugId, String name, int qty, String price) {
        cartItemRepository.save(new CartItem(7L, drugId, name, qty, new BigDecimal(price)));
    }

    private ResultActions checkout(String address) throws Exception {
        return mockMvc.perform(post("/checkout").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"address\":\"" + address + "\"}"));
    }
}
