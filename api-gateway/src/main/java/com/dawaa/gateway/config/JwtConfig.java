package com.dawaa.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.spec.SecretKeySpec;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Set;

@Configuration
public class JwtConfig {

    @Bean
    public ReactiveJwtDecoder jwtDecoder(
            @Value("${dawaa.jwt.secret}") String encodedSecret
    ) {
        byte[] secret = Base64.getDecoder().decode(encodedSecret);

        if (secret.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret must contain at least 32 bytes."
            );
        }

        var secretKey = new SecretKeySpec(secret, "HmacSHA256");

        NimbusReactiveJwtDecoder decoder =
                NimbusReactiveJwtDecoder
                        .withSecretKey(secretKey)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        OAuth2TokenValidator<Jwt> requiredClaims =
                this::validateRequiredClaims;

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        new JwtTimestampValidator(Duration.ZERO),
                        new JwtIssuerValidator("dawaa"),
                        requiredClaims
                )
        );

        return decoder;
    }

    private OAuth2TokenValidatorResult validateRequiredClaims(Jwt jwt) {

        Object role = jwt.getClaims().get("role");

        boolean validRole =
                role instanceof String roleName
                && Set.of("CUSTOMER", "PHARMACIST", "ADMIN")
                      .contains(roleName);

        boolean validSubject = false;

        try {
            validSubject = Long.parseLong(jwt.getSubject()) > 0;
        } catch (NumberFormatException exception) {
            validSubject = false;
        }

        Instant issuedAt = jwt.getIssuedAt();
        Instant expiresAt = jwt.getExpiresAt();

        boolean validLifetime =
                issuedAt != null
                && expiresAt != null
                && expiresAt.isAfter(Instant.now())
                && !issuedAt.isAfter(Instant.now().plusSeconds(30))
                && expiresAt.isAfter(issuedAt)
                && Duration.between(issuedAt, expiresAt)
                           .compareTo(Duration.ofMinutes(60)) <= 0;

        boolean validAudience =
                jwt.getAudience() != null
                && jwt.getAudience().contains("dawaa-api");

        if (validRole && validSubject
                && validLifetime && validAudience) {

            return OAuth2TokenValidatorResult.success();
        }

        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        "invalid_token",
                        "Invalid JWT claims.",
                        null
                )
        );
    }
}
