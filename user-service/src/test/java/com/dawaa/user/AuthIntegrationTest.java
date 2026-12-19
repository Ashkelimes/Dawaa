package com.dawaa.user;

import com.dawaa.common.annotation.Role;
import com.dawaa.user.config.AccountSeeder;
import com.dawaa.user.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.SignedJWT;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:dawaa_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "spring.cloud.service-registry.auto-registration.enabled=false",
        "dawaa.jwt.expiration-minutes=60",
        "dawaa.seed.enabled=true",
        "dawaa.seed.pharmacist.email=pharmacist@dawaa.local",
        "dawaa.seed.pharmacist.password=PharmacistTestOnly123!",
        "dawaa.seed.admin.email=admin@dawaa.local",
        "dawaa.seed.admin.password=AdminTestOnly123!"
})
class AuthIntegrationTest {

    private static final byte[] TEST_KEY =
            new SecureRandom().generateSeed(32);

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "dawaa.jwt.secret",
                () -> Base64.getEncoder().encodeToString(TEST_KEY)
        );
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AccountSeeder accountSeeder;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .build();
    }

    private ResultActions register(String email, String password)
            throws Exception {

        return mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "fullName": "Test Customer",
                            "email": "%s",
                            "password": "%s"
                        }
                        """.formatted(email, password)));
    }

    private ResultActions login(String email, String password)
            throws Exception {

        return mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "email": "%s",
                            "password": "%s"
                        }
                        """.formatted(email, password)));
    }

    @Test
    void registrationStoresHashedPassword() throws Exception {

        register("customer@example.com", "Password123!")
                .andExpect(status().isCreated());

        var user = userRepository
                .findByEmail("customer@example.com")
                .orElseThrow();

        assertEquals(Role.CUSTOMER, user.getRole());
        assertNotEquals("Password123!", user.getPasswordHash());

        assertTrue(passwordEncoder.matches(
                "Password123!",
                user.getPasswordHash()
        ));
    }

    @Test
    void loginReturnsValidJwtForSixtyMinutes() throws Exception {

        register("jwt@example.com", "Password123!")
                .andExpect(status().isCreated());

        var response = login("jwt@example.com", "Password123!")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.userId").exists())
                .andReturn();

        String token = JsonPath.read(
                response.getResponse().getContentAsString(),
                "$.token"
        );

        SignedJWT jwt = SignedJWT.parse(token);

        assertEquals(JWSAlgorithm.HS256, jwt.getHeader().getAlgorithm());
        assertTrue(jwt.verify(new MACVerifier(TEST_KEY)));

        var claims = jwt.getJWTClaimsSet();

        assertEquals("dawaa", claims.getIssuer());
        assertTrue(claims.getAudience().contains("dawaa-api"));
        assertEquals("CUSTOMER", claims.getStringClaim("role"));

        var user = userRepository
                .findByEmail("jwt@example.com")
                .orElseThrow();

        assertEquals(user.getId().toString(), claims.getSubject());

        assertEquals(3600L, Duration.between(
                claims.getIssueTime().toInstant(),
                claims.getExpirationTime().toInstant()
        ).toSeconds());
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {

        register("duplicate@example.com", "Password123!")
                .andExpect(status().isCreated());

        register("DUPLICATE@example.com", "Password123!")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.reason")
                        .value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void invalidCredentialsAreRejected() throws Exception {

        register("wrongpassword@example.com", "Password123!")
                .andExpect(status().isCreated());

        login("wrongpassword@example.com", "Incorrect123!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.reason")
                        .value("INVALID_CREDENTIALS"));
    }

    @Test
    void unknownEmailIsRejected() throws Exception {

        login("unknown@example.com", "Password123!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.reason")
                        .value("INVALID_CREDENTIALS"));
    }

    @Test
    void seededAccountsCanLogin() throws Exception {

        login("pharmacist@dawaa.local", "PharmacistTestOnly123!")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PHARMACIST"));

        login("admin@dawaa.local", "AdminTestOnly123!")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void invalidRegistrationIsRejected() throws Exception {

        register("invalid-email", "123")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.reason")
                        .value("VALIDATION_ERROR"));
    }

    @Test
    void seededAccountsAreIdempotent() throws Exception {

        long before = userRepository.count();

        accountSeeder.run(new DefaultApplicationArguments());

        assertEquals(before, userRepository.count());
    }

    @Test
    void publishesOpenApiDescription() throws Exception {

        mockMvc.perform(
                org.springframework.test.web.servlet.request
                        .MockMvcRequestBuilders.get("/openapi.json")
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").value("3.0.3"))
                .andExpect(jsonPath("$.paths['/auth/register'].post").exists())
                .andExpect(jsonPath("$.paths['/auth/login'].post").exists());
    }
}
