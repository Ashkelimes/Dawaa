package com.dawaa.prescription;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dawaa.prescription.repository.PrescriptionRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class PrescriptionIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired PrescriptionRepository repository;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void clean() {
        repository.deleteAll();
        jdbc.update("delete from audit_record"); // the repository is append-only, so tests clear the table directly
    }

    private long upload(String customerId, String type, byte[] bytes) throws Exception {
        MvcResult r = mvc.perform(multipart("/prescriptions")
                        .file(new MockMultipartFile("file", "rx", type, bytes))
                        .header("X-User-Id", customerId).header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        String body = r.getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    private String approveBody(LocalDate until) {
        return "{\"drugIds\":[5,6],\"validUntil\":\"" + until + "\"}";
    }

    @Test
    void customerUploadsAndSeesItInHisList() throws Exception {
        upload("1", "image/png", new byte[]{1, 2, 3});
        mvc.perform(get("/prescriptions/mine").header("X-User-Id", "1").header("X-User-Role", "CUSTOMER"))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/prescriptions/mine").header("X-User-Id", "2").header("X-User-Role", "CUSTOMER"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void wrongFileTypeAndBigFileAreRefusedAndNothingStored() throws Exception {
        mvc.perform(multipart("/prescriptions")
                        .file(new MockMultipartFile("file", "x.txt", "text/plain", new byte[]{1}))
                        .header("X-User-Id", "1").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.reason").value("INVALID_FILE"));
        mvc.perform(multipart("/prescriptions")
                        .file(new MockMultipartFile("file", "big.pdf", "application/pdf", new byte[5 * 1024 * 1024 + 1]))
                        .header("X-User-Id", "1").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isUnprocessableContent());
        assertEquals(0, repository.count());
    }

    @Test
    void onlyCustomersUploadAndOnlyPharmacistsSeeTheQueue() throws Exception {
        mvc.perform(get("/prescriptions/pending").header("X-User-Id", "1").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());
        mvc.perform(multipart("/prescriptions")
                        .file(new MockMultipartFile("file", "rx", "image/png", new byte[]{1}))
                        .header("X-User-Id", "9").header("X-User-Role", "PHARMACIST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void queueIsOldestFirst() throws Exception {
        long first = upload("1", "image/png", new byte[]{1});
        long second = upload("2", "image/png", new byte[]{2});
        mvc.perform(get("/prescriptions/pending").header("X-User-Id", "9").header("X-User-Role", "PHARMACIST"))
                .andExpect(jsonPath("$[0].id").value(first))
                .andExpect(jsonPath("$[1].id").value(second));
    }

    @Test
    void approvalCoversDrugsUntilDateThenExpires() throws Exception {
        long id = upload("1", "image/png", new byte[]{1});
        mvc.perform(post("/prescriptions/" + id + "/approve").header("X-User-Id", "9").header("X-User-Role", "PHARMACIST")
                        .contentType(MediaType.APPLICATION_JSON).content(approveBody(LocalDate.now().plusDays(30))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mvc.perform(get("/prescriptions/coverage").param("userId", "1").param("drugId", "5"))
                .andExpect(jsonPath("$.covered").value(true));
        mvc.perform(get("/prescriptions/coverage").param("userId", "1").param("drugId", "7"))
                .andExpect(jsonPath("$.covered").value(false));
        mvc.perform(get("/prescriptions/coverage").param("userId", "2").param("drugId", "5"))
                .andExpect(jsonPath("$.covered").value(false));

        // DOM-2: after the valid-until date it no longer counts
        var p = repository.findById(id).orElseThrow();
        p.setValidUntil(LocalDate.now().minusDays(1));
        repository.save(p);
        mvc.perform(get("/prescriptions/coverage").param("userId", "1").param("drugId", "5"))
                .andExpect(jsonPath("$.covered").value(false));
    }

    @Test
    void rejectNeedsNoteAndPendingPrescriptionCoversNothing() throws Exception {
        long id = upload("1", "image/png", new byte[]{1});
        mvc.perform(post("/prescriptions/" + id + "/reject").header("X-User-Id", "9").header("X-User-Role", "PHARMACIST")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"\"}"))
                .andExpect(status().isUnprocessableContent());
        mvc.perform(post("/prescriptions/" + id + "/reject").header("X-User-Id", "9").header("X-User-Role", "PHARMACIST")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Unreadable\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.reviewNote").value("Unreadable"));
        mvc.perform(get("/prescriptions/coverage").param("userId", "1").param("drugId", "5"))
                .andExpect(jsonPath("$.covered").value(false));
    }

    @Test
    void aPrescriptionCanBeReviewedOnlyOnce() throws Exception {
        long id = upload("1", "image/png", new byte[]{1});
        mvc.perform(post("/prescriptions/" + id + "/approve").header("X-User-Id", "9").header("X-User-Role", "PHARMACIST")
                .contentType(MediaType.APPLICATION_JSON).content(approveBody(LocalDate.now().plusDays(5))));
        mvc.perform(post("/prescriptions/" + id + "/reject").header("X-User-Id", "9").header("X-User-Role", "PHARMACIST")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"late\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void imageIsVisibleOnlyToOwnerAndPharmacists() throws Exception {
        long id = upload("1", "image/png", new byte[]{7, 7, 7});
        mvc.perform(get("/prescriptions/" + id + "/image").header("X-User-Id", "1").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isOk()).andExpect(content().bytes(new byte[]{7, 7, 7}));
        mvc.perform(get("/prescriptions/" + id + "/image").header("X-User-Id", "9").header("X-User-Role", "PHARMACIST"))
                .andExpect(status().isOk());
        mvc.perform(get("/prescriptions/" + id + "/image").header("X-User-Id", "2").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void decisionsAreAuditedAndAdminCanFilterTheLog() throws Exception {
        long a = upload("1", "image/png", new byte[]{1});
        long b = upload("2", "image/png", new byte[]{2});
        mvc.perform(post("/prescriptions/" + a + "/approve").header("X-User-Id", "9").header("X-User-Role", "PHARMACIST")
                .contentType(MediaType.APPLICATION_JSON).content(approveBody(LocalDate.now().plusDays(5))));
        mvc.perform(post("/prescriptions/" + b + "/reject").header("X-User-Id", "9").header("X-User-Role", "PHARMACIST")
                .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"no\"}"));

        mvc.perform(get("/audit").header("X-User-Id", "1").header("X-User-Role", "ADMIN"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].actor").value("9"));
        mvc.perform(get("/audit").param("action", "PRESCRIPTION_REJECTED").header("X-User-Id", "1").header("X-User-Role", "ADMIN"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].target").value("Prescription:" + b));
        mvc.perform(get("/audit").param("from", LocalDate.now().plusDays(1).toString()).header("X-User-Id", "1").header("X-User-Role", "ADMIN"))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/audit").header("X-User-Id", "1").header("X-User-Role", "PHARMACIST")).andExpect(status().isForbidden());
    }

    @Test
    void refusedDecisionIsNotAudited() throws Exception {
        long id = upload("1", "image/png", new byte[]{1});
        mvc.perform(post("/prescriptions/" + id + "/reject").header("X-User-Id", "9").header("X-User-Role", "PHARMACIST")
                .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"\"}"));
        mvc.perform(get("/audit").header("X-User-Id", "1").header("X-User-Role", "ADMIN")).andExpect(jsonPath("$.length()").value(0));
    }
}
