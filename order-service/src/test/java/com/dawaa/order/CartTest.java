package com.dawaa.order;

import com.dawaa.order.client.CatalogClient;
import com.dawaa.order.dto.Classification;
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

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CartTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CartItemRepository cartItemRepository;

    @MockitoBean
    private CatalogClient catalogClient;

    @BeforeEach
    void setUp() {
        cartItemRepository.deleteAll();
        when(catalogClient.getDrug(1L)).thenReturn(new DrugDto(1L, "Panadol", "Pain relief",
                new BigDecimal("35.00"), Classification.OTC, null, 10));
        when(catalogClient.getDrug(2L)).thenReturn(new DrugDto(2L, "Vitamin C", "Vitamins",
                new BigDecimal("60.00"), Classification.OTC, null, 5));
    }

    @Test
    void addItemsAndCalculateTotal() throws Exception {
        addToCart(1L, 2).andExpect(status().isOk());
        addToCart(2L, 1).andExpect(status().isOk());

        mockMvc.perform(get("/cart").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.total").value(130.00))
                .andExpect(header().string("X-Aspect-Trace", containsString("RoleAuthorization: passed")));
    }

    @Test
    void addingSameDrugTwiceIncreasesQuantity() throws Exception {
        addToCart(1L, 2);
        addToCart(1L, 3)
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(5))
                .andExpect(jsonPath("$.total").value(175.00));
    }

    @Test
    void removeItem() throws Exception {
        addToCart(1L, 2);
        addToCart(2L, 1);

        mockMvc.perform(delete("/cart/items/1").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.total").value(60.00));
    }

    @Test
    void cartsAreSeparatedByCustomer() throws Exception {
        addToCart(1L, 2);

        mockMvc.perform(get("/cart").header("X-User-Id", "8").header("X-User-Role", "CUSTOMER"))
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void refusesMoreThanStock() throws Exception {
        addToCart(2L, 6)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.reason").value("NO_STOCK"));
    }

    @Test
    void pharmacistCannotUseCart() throws Exception {
        mockMvc.perform(post("/cart/items").header("X-User-Id", "7").header("X-User-Role", "PHARMACIST")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"drugId\":1,\"qty\":1}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("FORBIDDEN"));
    }

    private ResultActions addToCart(Long drugId, int qty) throws Exception {
        return mockMvc.perform(post("/cart/items").header("X-User-Id", "7").header("X-User-Role", "CUSTOMER")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"drugId\":" + drugId + ",\"qty\":" + qty + "}"));
    }
}
