package com.ventureseed.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {
    private static final String AUTH_PREFIX = "/api/auth/";
    private static final Set<String> CAMPAIGN_WRITERS = Set.of("CREATOR", "ADMIN");
    private static final Set<String> CONTRIBUTORS = Set.of("CREATOR", "CONTRIBUTOR");

    private final SecretKey signingKey;
    private final AccountStatusVerifier accountStatusVerifier;

    @Autowired
    public JwtGatewayFilter(
            @Value("${security.jwt.secret}") String secret,
            AccountStatusVerifier accountStatusVerifier) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accountStatusVerifier = accountStatusVerifier;
    }

    JwtGatewayFilter(String secret) {
        this(secret, (userId, bearerToken) -> Mono.just(true));
    }

    @Override
    public int getOrder() {
        return -1;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (path.startsWith(AUTH_PREFIX) || isPublicSwaggerPath(path)) {
            return chain.filter(exchange);
        }

        String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() <= 7) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "A valid Bearer token is required");
        }

        Claims claims;
        try {
            claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(authorization.substring(7))
                    .getPayload();
        } catch (JwtException | IllegalArgumentException exception) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "Bearer token is invalid or expired");
        }

        String role = claims.get("role", String.class);
        String userId = claims.getSubject();
        if (role == null || userId == null || userId.isBlank()) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "Bearer token does not contain user identity and role");
        }
        if (!isAllowed(path, exchange.getRequest().getMethod(), role)) {
            return writeError(exchange, HttpStatus.FORBIDDEN, "Your role is not allowed to perform this action");
        }

        Mono<Optional<Boolean>> activeCheck = accountStatusVerifier.isActive(userId, authorization)
                .map(Optional::of)
                .onErrorResume(error -> Mono.just(Optional.empty()));
        return activeCheck.flatMap(result -> {
            if (result.isEmpty()) {
                return writeError(exchange, HttpStatus.SERVICE_UNAVAILABLE,
                        "Account status could not be verified; try again when Auth Service is available");
            }
            if (!result.get()) {
                return writeError(exchange, HttpStatus.UNAUTHORIZED, "This account is deactivated");
            }
            return chain.filter(exchange);
        });
    }

    private boolean isPublicSwaggerPath(String path) {
        return path.equals("/swagger-ui.html")
                || path.startsWith("/swagger-ui/")
                || path.startsWith("/webjars/")
                || path.equals("/auth/v3/api-docs")
                || path.equals("/campaign/v3/api-docs")
                || path.equals("/contribution/v3/api-docs")
                || path.equals("/payment/v3/api-docs");
    }

    private boolean isAllowed(String path, HttpMethod method, String role) {
        if (path.startsWith("/api/admin/")) return "ADMIN".equals(role);
        if (path.equals("/api/campaigns") && HttpMethod.POST.equals(method)) return CAMPAIGN_WRITERS.contains(role);
        if (path.startsWith("/api/campaigns/") &&
                (HttpMethod.PUT.equals(method) || HttpMethod.DELETE.equals(method))) {
            return CAMPAIGN_WRITERS.contains(role);
        }
        if (path.equals("/api/contributions") && HttpMethod.POST.equals(method)) return CONTRIBUTORS.contains(role);
        return true;
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String message) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"status\":" + status.value() + ",\"error\":\"" + status.getReasonPhrase()
                + "\",\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}