package com.dawaa.user.security;

import com.dawaa.user.entity.User;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final byte[] secret;
    private final long expirationMinutes;

    public JwtService(
            @Value("${dawaa.jwt.secret}") String encodedSecret,
            @Value("${dawaa.jwt.expiration-minutes:60}") long expirationMinutes
    ) {
        this.secret = Base64.getDecoder().decode(encodedSecret);

        if (secret.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret must contain at least 32 bytes."
            );
        }

        if (expirationMinutes <= 0) {
            throw new IllegalArgumentException(
                    "JWT expiration must be positive."
            );
        }

        this.expirationMinutes = expirationMinutes;
    }

    public String generateToken(User user) {

        Instant now = Instant.now();

        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(user.getId().toString())
                .issuer("dawaa")
                .audience("dawaa-api")
                .claim("role", user.getRole().name())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(
                        now.plus(expirationMinutes, ChronoUnit.MINUTES)
                ))
                .jwtID(UUID.randomUUID().toString())
                .build();

        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.HS256)
                        .type(JOSEObjectType.JWT)
                        .build(),
                claims
        );

        try {
            jwt.sign(new MACSigner(secret));
            return jwt.serialize();

        } catch (JOSEException exception) {
            throw new IllegalStateException(
                    "Unable to generate authentication token.",
                    exception
            );
        }
    }
}
