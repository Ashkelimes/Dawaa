package com.dawaa.gateway;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.*;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.net.InetSocketAddress;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "eureka.client.enabled=false",
                "spring.cloud.service-registry.auto-registration.enabled=false",
                "spring.cloud.loadbalancer.cache.enabled=false"
        }
)
class GatewayIntegrationTest {

    private static final byte[] KEY =
            new SecureRandom().generateSeed(32);

    private static final HttpServer BACKEND = createBackend();

    @LocalServerPort
    private int port;

    private WebTestClient client;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {

        registry.add(
                "dawaa.jwt.secret",
                () -> Base64.getEncoder().encodeToString(KEY)
        );

        registry.add(
                "dawaa.frontend.origin",
                () -> "http://localhost:5173"
        );

        for (String service : new String[]{
                "user-service",
                "catalog-service",
                "prescription-service",
                "order-service"
        }) {
            registry.add(
                    "spring.cloud.discovery.client.simple.instances."
                            + service + "[0].uri",
                    () -> "http://127.0.0.1:"
                            + BACKEND.getAddress().getPort()
            );
        }
    }

    private static HttpServer createBackend() {

        try {
            HttpServer server = HttpServer.create(
                    new InetSocketAddress("127.0.0.1", 0),
                    0
            );

            server.createContext("/", exchange -> {

                var requestHeaders = exchange.getRequestHeaders();
                var responseHeaders = exchange.getResponseHeaders();

                String userId = requestHeaders.getFirst("X-User-Id");
                String role = requestHeaders.getFirst("X-User-Role");

                if (userId != null) {
                    responseHeaders.set("X-Test-User-Id", userId);
                }

                if (role != null) {
                    responseHeaders.set("X-Test-Role", role);
                }

                if (requestHeaders.getFirst("Authorization") != null) {
                    responseHeaders.set(
                            "X-Test-Authorization-Present", "true"
                    );
                }

                responseHeaders.set(
                        "X-Test-Path",
                        exchange.getRequestURI().getPath()
                );

                responseHeaders.set(
                        "X-Aspect-Trace",
                        "PerformanceMonitor: normal"
                );

                exchange.sendResponseHeaders(200, -1);
                exchange.close();
            });

            server.start();
            return server;

        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    @AfterAll
    static void shutdownBackend() {
        BACKEND.stop(0);
    }

    @BeforeEach
    void setup() {
        client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    private String token(
            String subject,
            String role,
            String issuer,
            String audience,
            Instant issuedAt,
            byte[] signingKey
    ) throws Exception {

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(subject)
                .claim("role", role)
                .issuer(issuer)
                .audience(audience)
                .issueTime(Date.from(issuedAt))
                .expirationTime(Date.from(issuedAt.plusSeconds(3600)))
                .build();

        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.HS256)
                        .type(JOSEObjectType.JWT)
                        .build(),
                claims
        );

        jwt.sign(new MACSigner(signingKey));

        return jwt.serialize();
    }

    private String validToken(String role) throws Exception {
        return token(
                "42",
                role,
                "dawaa",
                "dawaa-api",
                Instant.now().minusSeconds(2),
                KEY
        );
    }

    private void expectUnauthorized(String token) {
        client.get()
                .uri("/cart")
                .headers(headers -> headers.setBearerAuth(token))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void validTokenOverwritesForgedIdentityHeaders()
            throws Exception {

        client.get()
                .uri("/cart")
                .headers(headers ->
                        headers.setBearerAuth(validTokenUnchecked("CUSTOMER")))
                .header("X-User-Id", "999")
                .header("X-User-Role", "ADMIN")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Test-User-Id", "42")
                .expectHeader().valueEquals("X-Test-Role", "CUSTOMER")
                .expectHeader().doesNotExist("X-Test-Authorization-Present")
                .expectHeader().valueEquals(
                        "X-Aspect-Trace",
                        "PerformanceMonitor: normal"
                );
    }

    private String validTokenUnchecked(String role) {
        try {
            return validToken(role);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Test
    void missingTokenRejectsForgedIdentityHeaders() {

        client.get()
                .uri("/cart")
                .header("X-User-Id", "999")
                .header("X-User-Role", "ADMIN")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.reason").isEqualTo("UNAUTHORIZED");
    }

    @Test
    void malformedAndWronglySignedTokensAreRejected()
            throws Exception {

        expectUnauthorized("invalid.jwt.token");

        byte[] wrongKey =
                new SecureRandom().generateSeed(32);

        expectUnauthorized(token(
                "42", "ADMIN", "dawaa", "dawaa-api",
                Instant.now().minusSeconds(2), wrongKey
        ));
    }

    @Test
    void expiredTokenIsRejected() throws Exception {

        expectUnauthorized(token(
                "42", "CUSTOMER", "dawaa", "dawaa-api",
                Instant.now().minusSeconds(3700), KEY
        ));
    }

    @Test
    void incorrectIssuerAndAudienceAreRejected()
            throws Exception {

        expectUnauthorized(token(
                "42", "CUSTOMER", "wrong-issuer", "dawaa-api",
                Instant.now().minusSeconds(2), KEY
        ));

        expectUnauthorized(token(
                "42", "CUSTOMER", "dawaa", "wrong-audience",
                Instant.now().minusSeconds(2), KEY
        ));
    }

    @Test
    void invalidRoleAndUserIdAreRejected() throws Exception {

        expectUnauthorized(token(
                "42", "SUPER_ADMIN", "dawaa", "dawaa-api",
                Instant.now().minusSeconds(2), KEY
        ));

        expectUnauthorized(token(
                "not-a-number", "CUSTOMER", "dawaa", "dawaa-api",
                Instant.now().minusSeconds(2), KEY
        ));
    }

    @Test
    void publicAuthenticationRoutesStripForgedHeaders() {

        for (String path : new String[]{
                "/auth/register", "/auth/login"
        }) {
            client.post()
                    .uri(path)
                    .header("X-User-Id", "999")
                    .header("X-User-Role", "ADMIN")
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().doesNotExist("X-Test-User-Id")
                    .expectHeader().doesNotExist("X-Test-Role");
        }
    }

    @Test
    void catalogBrowsingIsPublic() {

        client.get()
                .uri("/drugs")
                .header("X-User-Role", "ADMIN")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().doesNotExist("X-Test-Role");

        client.get()
                .uri("/drugs/1")
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void protectedRoutesAndAuditAliasesAreRouted()
            throws Exception {

        String token = validToken("ADMIN");

        client.get()
                .uri("/prescriptions/pending")
                .headers(headers -> headers.setBearerAuth(token))
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(
                        "X-Test-Path", "/prescriptions/pending"
                );

        for (String path : new String[]{
                "/audit/prescriptions", "/audit/orders"
        }) {
            client.get()
                    .uri(path)
                    .headers(headers -> headers.setBearerAuth(token))
                    .exchange()
                    .expectStatus().isOk()
                    .expectHeader().valueEquals(
                            "X-Test-Path", "/audit"
                    );
        }
    }

    @Test
    void internalServiceEndpointsAreNotPubliclyRouted() {

        client.get()
                .uri("/prescriptions/coverage")
                .exchange()
                .expectStatus().isNotFound();

        client.get()
                .uri("/orders/history/42/1")
                .exchange()
                .expectStatus().isNotFound();

        client.post()
                .uri("/stock/reserve")
                .exchange()
                .expectStatus().isNotFound();

        client.post()
                .uri("/charge")
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void frontendCorsPreflightIsAllowed() {

        client.options()
                .uri("/cart")
                .header(
                        HttpHeaders.ORIGIN,
                        "http://localhost:5173"
                )
                .header(
                        HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD,
                        "GET"
                )
                .header(
                        HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                        "authorization"
                )
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        "http://localhost:5173"
                );
    }
}
