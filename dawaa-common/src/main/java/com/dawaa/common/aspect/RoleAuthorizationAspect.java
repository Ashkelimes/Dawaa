package com.dawaa.common.aspect;

import com.dawaa.common.annotation.RequiresRole;
import com.dawaa.common.context.RequestUserContext;
import com.dawaa.common.exception.DawaaException;
import com.dawaa.common.trace.AspectTrace;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;

import java.util.Arrays;

@Aspect
@Order(1)
public class RoleAuthorizationAspect {

    @Before(value = "@annotation(requiresRole)",
            argNames = "requiresRole")
    public void authorize(RequiresRole requiresRole) {

        boolean authorized = RequestUserContext.currentUser()
                .map(user -> Arrays.stream(requiresRole.value())
                        .anyMatch(role -> role == user.role()))
                .orElse(false);

        if (!authorized) {

            AspectTrace.record(
                    "RoleAuthorization",
                    "blocked"
            );

            throw new DawaaException(
                    "FORBIDDEN",
                    "You do not have permission to perform this action.",
                    HttpStatus.FORBIDDEN
            );
        }

        AspectTrace.record(
                "RoleAuthorization",
                "passed"
        );
    }
}
