package com.dawaa.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dawaa.catalog.model.Classification;
import com.dawaa.catalog.model.Drug;
import com.dawaa.catalog.repository.DrugRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CatalogIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired DrugRepository drugs;

    Long panadol;
    Long tramadol;

    @BeforeEach
    void setUp() {
        drugs.deleteAll();
        panadol = drugs.save(new Drug("Panadol", "Pain relief", 35.0, Classification.OTC, null, 10)).getId();
        tramadol = drugs.save(new Drug("Tramadol", "Pain relief", 150.0, Classification.CONTROLLED, 20, 5)).getId();
    }

    @Test
    void searchByNameAndCategoryIsPublic() throws Exception {
        mvc.perform(get("/drugs").param("name", "pana"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].classification").value("OTC"));
        mvc.perform(get("/drugs").param("category", "pain relief"))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void customerCannotAddDrug() throws Exception {
        mvc.perform(post("/drugs").header("X-User-Role", "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"price\":1,\"classification\":\"OTC\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.reason").value("FORBIDDEN"));
    }

    @Test
    void adminAddsControlledDrugWithLimit() throws Exception {
        mvc.perform(post("/drugs").header("X-User-Id", "1").header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Morphine\",\"category\":\"Pain\",\"price\":300,"
                                + "\"classification\":\"CONTROLLED\",\"maxQtyPer30Days\":10,\"stock\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maxQtyPer30Days").value(10));
    }

    @Test
    void controlledDrugWithoutLimitIsRejected() throws Exception {
        mvc.perform(post("/drugs").header("X-User-Id", "1").header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Morphine\",\"price\":300,\"classification\":\"CONTROLLED\"}"))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void adminSetsStock() throws Exception {
        mvc.perform(put("/drugs/" + panadol + "/stock").header("X-User-Id", "1").header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":99}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(99));
    }

    @Test
    void reserveThenReleaseRestoresStock() throws Exception {
        String body = "{\"orderRef\":\"O1\",\"items\":[{\"drugId\":" + panadol + ",\"qty\":4}]}";
        mvc.perform(post("/stock/reserve").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mvc.perform(get("/drugs/" + panadol)).andExpect(jsonPath("$.stock").value(6));

        // same order reference again: nothing reserved twice
        mvc.perform(post("/stock/reserve").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mvc.perform(get("/drugs/" + panadol)).andExpect(jsonPath("$.stock").value(6));

        mvc.perform(post("/stock/release").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderRef\":\"O1\"}"))
                .andExpect(jsonPath("$.released").value(1));
        mvc.perform(get("/drugs/" + panadol)).andExpect(jsonPath("$.stock").value(10));

        // releasing again does nothing
        mvc.perform(post("/stock/release").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderRef\":\"O1\"}"))
                .andExpect(jsonPath("$.released").value(0));
        mvc.perform(get("/drugs/" + panadol)).andExpect(jsonPath("$.stock").value(10));
    }

    @Test
    void reservationIsAllOrNothing() throws Exception {
        // panadol is fine (qty 3) but tramadol is short (stock 5, asked 9)
        String body = "{\"orderRef\":\"O2\",\"items\":[{\"drugId\":" + panadol + ",\"qty\":3},"
                + "{\"drugId\":" + tramadol + ",\"qty\":9}]}";
        mvc.perform(post("/stock/reserve").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.reason").value("NO_STOCK"));
        mvc.perform(get("/drugs/" + panadol)).andExpect(jsonPath("$.stock").value(10));
        mvc.perform(get("/drugs/" + tramadol)).andExpect(jsonPath("$.stock").value(5));
    }
}
