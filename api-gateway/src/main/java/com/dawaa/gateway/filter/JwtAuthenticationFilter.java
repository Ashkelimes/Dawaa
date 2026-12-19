package com.dawaa.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;

import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

@Component
public class JwtAuthenticationFilter
        implements GlobalFilter, Ordered {

    private final ReactiveJwtDecoder jwtDecoder;

    public JwtAuthenticationFilter(ReactiveJwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    @Override
    public int getOrder() {
        return -100;
    }

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain
    ) {
        ServerHttpRequest request = exchange.getRequest();

        String path = request.getPath()
                .pathWithinApplication()
                .value();

        HttpMethod method = request.getMethod();

        boolean publicAuth =
                HttpMethod.POST.equals(method)
                && (path.equals("/auth/register")
                    || path.equals("/auth/login"));

        boolean publicCatalog =
                HttpMethod.GET.equals(method)
                && (path.equals("/drugs")
                    || path.matches("/drugs/[^/]+"));

        List<String> authorizationHeaders =
                request.getHeaders().get(HttpHeaders.AUTHORIZATION);

        if (publicAuth) {
            return forward(exchange, chain, null);
        }

        if (authorizationHeaders == null
                || authorizationHeaders.isEmpty()) {

            if (publicCatalog) {
                return forward(exchange, chain, null);
            }

            return unauthorized(exchange);
        }

        if (authorizationHeaders.size() != 1) {
            return unauthorized(exchange);
        }

        String authorization = authorizationHeaders.get(0);

        if (!authorization.regionMatches(
                true, 0, "Bearer ", 0, 7)) {

            return unauthorized(exchange);
        }

        String token = authorization.substring(7).trim();

        if (token.isBlank()
                || token.chars().anyMatch(Character::isWhitespace)) {

            return unauthorized(exchange);
        }

        return Mono.defer(() -> jwtDecoder.decode(token))
                .onErrorResume(
                        JwtException.class,
                        exception -> Mono.empty()
                )
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(jwt -> jwt.isPresent()
                        ? forward(exchange, chain, jwt.get())
                        : unauthorized(exchange));
    }

    private Mono<Void> forward(
            ServerWebExchange exchange,
            GatewayFilterChain chain,
            Jwt jwt
    ) {
        ServerHttpRequest request = exchange.getRequest()
                .mutate()
                .headers(headers -> {

                    headers.remove("X-User-Id");
                    headers.remove("X-User-Role");

                    headers.remove(HttpHeaders.AUTHORIZATION);

                    if (jwt != null) {
                        headers.set(
                                "X-User-Id",
                                jwt.getSubject()
                        );

                        headers.set(
                                "X-User-Role",
                                jwt.getClaimAsString("role")
                        );
                    }
                })
                .build();

        return chain.filter(
                exchange.mutate().request(request).build()
        );
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {

        var response = exchange.getResponse();

        response.setStatusCode(HttpStatus.UNAUTHORIZED);

        response.getHeaders()
                .setContentType(MediaType.APPLICATION_JSON);

        response.getHeaders()
                .set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");

        response.getHeaders()
                .set(HttpHeaders.CACHE_CONTROL, "no-store");

        byte[] body = """
                {
                    "reason": "UNAUTHORIZED",
                    "message": "A valid authentication token is required."
                }
                """.getBytes(StandardCharsets.UTF_8);

        return response.writeWith(
                Mono.just(response.bufferFactory().wrap(body))
        );
    }
}
