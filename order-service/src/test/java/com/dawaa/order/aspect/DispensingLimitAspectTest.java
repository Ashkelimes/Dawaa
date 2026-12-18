package com.dawaa.order.aspect;

import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.client.PrescriptionClient;
import com.dawaa.order.dto.Classification;
import com.dawaa.order.dto.CoverageResponse;
import com.dawaa.order.dto.DrugDto;
import com.dawaa.order.model.Order;
import com.dawaa.order.model.OrderItem;
import com.dawaa.order.repository.CartItemRepository;
import com.dawaa.order.repository.OrderRepository;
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
import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DispensingLimitAspectTest {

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

    @BeforeEach
    void setUp() {
        cartItemRepository.deleteAll();
        orderRepository.deleteAll();
        when(catalogClient.getDrug(5L)).thenReturn(new DrugDto(5L, "Tramadol", "Pain relief",
                new BigDecimal("150.00"), Classification.CONTROLLED, 20, 100));
        when(catalogClient.getDrug(3L)).thenReturn(new DrugDto(3L, "Augmentin", "Antibiotics",
                new BigDecimal("120.00"), Classification.PRESCRIPTION_ONLY, null, 100));
        when(prescriptionClient.coverage(any(), any())).thenReturn(new CoverageResponse(true));
    }

    @Test
    void quantityWithinLimitIsAllowed() throws Exception {
        saveOrder(7L, 5L, 15, 10);

        addToCart(5L, 5)
                .andExpect(status().isOk())
                .andExpect(header().string("X-Aspect-Trace", containsString("DispensingLimit: passed")));
    }

    @Test
    void quantityOverLimitIsBlocked() throws Exception {
        saveOrder(7L, 5L, 15, 10);

        addToCart(5L, 6)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.reason").value("LIMIT_REACHED"))
                .andExpect(header().string("X-Aspect-Trace", containsString("DispensingLimit: blocked")));
    }

    @Test
    void quantityAlreadyInCartIsCounted() throws Exception {
        saveOrder(7L, 5L, 15, 10);
        addToCart(5L, 3).andExpect(status().isOk());

        addToCart(5L, 3)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.reason").value("LIMIT_REACHED"));
    }

    @Test
    void ordersOlderThan30DaysAreNotCounted() throws Exception {
        saveOrder(7L, 5L, 20, 31);

        addToCart(5L, 20).andExpect(status().isOk());
    }

    @Test
    void nonControlledDrugHasNoLimit() throws Exception {
        addToCart(3L, 50).andExpect(status().isOk());
    }

    private void saveOrder(Long customerId, Long drugId, int qty, int daysAgo) {
        Order order = new Order(UUID.randomUUID().toString(), customerId, "Cairo", BigDecimal.TEN,
                "TX-1", LocalDateTime.now().minusDays(daysAgo));
        order.getItems().add(new OrderItem(drugId, "Tramadol", qty, new BigDecimal("150.00")));
        orderRepository.save(order);
    }

    private ResultActions addToCart(Long drugId, int qty) throws Exception {
        return mockMvc.perform(post("/cart/items").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"drugId\":" + drugId + ",\"qty\":" + qty + "}"));
    }
}
