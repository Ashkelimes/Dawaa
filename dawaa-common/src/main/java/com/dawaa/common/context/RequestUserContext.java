package com.dawaa.common.context;

import com.dawaa.common.annotation.Role;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;

public final class RequestUserContext {

    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USER_ROLE_HEADER = "X-User-Role";

    private RequestUserContext() {
    }

    public record AuthenticatedUser(String userId, Role role) {
    }

    public static Optional<AuthenticatedUser> currentUser() {

        if (!(RequestContextHolder.getRequestAttributes()
                instanceof ServletRequestAttributes attributes)) {
            return Optional.empty();
        }

        HttpServletRequest request = attributes.getRequest();

        String userId = request.getHeader(USER_ID_HEADER);
        String roleHeader = request.getHeader(USER_ROLE_HEADER);

        if (userId == null || userId.isBlank()
                || roleHeader == null || roleHeader.isBlank()) {
            return Optional.empty();
        }

        try {
            Role role = Role.valueOf(roleHeader);

            return Optional.of(
                    new AuthenticatedUser(userId, role)
            );

        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
