package com.dawaa.prescription.aspect;

import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.annotation.Role;
import com.dawaa.prescription.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;

/**
 * TEMPORARY copy: the shared RoleAuthorizationAspect belongs to dawaa-common (Member 1).
 * When it is merged, delete this class and rely on the shared one.
 * Reads the role the Gateway puts in X-User-Role.
 */
@Aspect
@Component
@Order(1)
public class RoleAuthorizationAspect {

    @Before("@annotation(requiresRole)")
    public void check(RequiresRole requiresRole) {
        HttpServletRequest request =
                ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        String header = request.getHeader("X-User-Role");
        boolean allowed = header != null && Arrays.stream(requiresRole.value())
                .map(Role::name).anyMatch(r -> r.equalsIgnoreCase(header));
        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "This action needs the role: " + Arrays.toString(requiresRole.value()));
        }
    }
}
