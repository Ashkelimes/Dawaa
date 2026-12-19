package com.dawaa.common.trace;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class AspectTraceFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        AspectTrace.clear(request);

        try {

            filterChain.doFilter(request, response);

        } finally {

            try {

                String trace = AspectTrace.headerValue(request);

                if (!trace.isBlank() && !response.isCommitted()) {
                    response.setHeader(
                            AspectTrace.HEADER_NAME,
                            trace
                    );
                }

            } finally {
                AspectTrace.clear(request);
            }
        }
    }
}
