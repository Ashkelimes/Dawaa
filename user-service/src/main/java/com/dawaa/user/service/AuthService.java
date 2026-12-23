package com.dawaa.user.service;

import com.dawaa.common.annotation.Role;
import com.dawaa.common.exception.DawaaException;

import com.dawaa.user.dto.RegisterRequest;
import com.dawaa.user.dto.LoginRequest;
import com.dawaa.user.dto.LoginResponse;
import com.dawaa.user.entity.User;
import com.dawaa.user.repository.UserRepository;
import com.dawaa.user.security.JwtService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;

        this.dummyPasswordHash = passwordEncoder.encode(
                UUID.randomUUID().toString()
        );
    }

    @Transactional
    public void register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        if (!isValidPasswordLength(request.password())
                || request.password().length() < 8) {
            throw new DawaaException(
                    "INVALID_PASSWORD",
                    "Password must have at least 8 characters and at most 72 UTF-8 bytes.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (userRepository.existsByEmail(email)) {
            throw duplicateEmail();
        }

        User user = new User(
                request.fullName().strip(),
                email,
                passwordEncoder.encode(request.password()),
                Role.CUSTOMER
        );

        try {
            userRepository.saveAndFlush(user);

        } catch (DataIntegrityViolationException exception) {
            throw duplicateEmail();
        }
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        if (!isValidPasswordLength(request.password())) {
            throw invalidCredentials();
        }

        User user = userRepository
                .findByEmail(normalizeEmail(request.email()))
                .orElse(null);

        String hash = user == null
                ? dummyPasswordHash
                : user.getPasswordHash();

        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                hash
        );

        if (user == null || !passwordMatches) {
            throw invalidCredentials();
        }

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token,
                user.getRole(),
                user.getId()
        );
    }

    private String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private boolean isValidPasswordLength(String password) {
        return password != null
                && password.indexOf('\0') == -1
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    private DawaaException duplicateEmail() {
        return new DawaaException(
                "EMAIL_ALREADY_EXISTS",
                "An account with this email already exists.",
                HttpStatus.CONFLICT
        );
    }

    private DawaaException invalidCredentials() {
        return new DawaaException(
                "INVALID_CREDENTIALS",
                "Invalid email or password.",
                HttpStatus.UNAUTHORIZED
        );
    }
}
