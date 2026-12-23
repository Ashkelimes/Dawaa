package com.dawaa.user.config;

import com.dawaa.common.annotation.Role;
import com.dawaa.user.entity.User;
import com.dawaa.user.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
@ConditionalOnProperty(
        name = "dawaa.seed.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class AccountSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final String pharmacistEmail;
    private final String pharmacistPassword;
    private final String adminEmail;
    private final String adminPassword;

    public AccountSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,

            @Value("${dawaa.seed.pharmacist.email}") String pharmacistEmail,
            @Value("${dawaa.seed.pharmacist.password}") String pharmacistPassword,

            @Value("${dawaa.seed.admin.email}") String adminEmail,
            @Value("${dawaa.seed.admin.password}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.pharmacistEmail = pharmacistEmail;
        this.pharmacistPassword = pharmacistPassword;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        seed(
                "Dawaa Pharmacist",
                pharmacistEmail,
                pharmacistPassword,
                Role.PHARMACIST
        );

        seed(
                "Dawaa Administrator",
                adminEmail,
                adminPassword,
                Role.ADMIN
        );
    }

    private void seed(
            String fullName,
            String email,
            String password,
            Role role
    ) {
        String normalizedEmail = email.strip()
                .toLowerCase(Locale.ROOT);

        var existing = userRepository.findByEmail(normalizedEmail);

        if (existing.isPresent()) {

            if (existing.get().getRole() != role) {
                throw new IllegalStateException(
                        "Seed account email is assigned to another role."
                );
            }

            return;
        }

        if (password.isBlank()
                || password.length() < 8
                || password.indexOf('\0') != -1
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Invalid password configured for seeded account."
            );
        }

        userRepository.saveAndFlush(new User(
                fullName,
                normalizedEmail,
                passwordEncoder.encode(password),
                role
        ));
    }
}
