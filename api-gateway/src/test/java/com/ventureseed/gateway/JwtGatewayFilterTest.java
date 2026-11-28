package com.ventureseed.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

class JwtGatewayFilterTest {
    private static final String SECRET = "ventureseed-test-key-that-is-at-least-32-bytes";
    private JwtGatewayFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtGatewayFilter(SECRET);
    }

    @Test
    void publicRegistrationDoesNotRequireBearerToken() {
        AtomicInteger forwarded = new AtomicInteger();
        MockServerWebExchange exchange = exchange(HttpMethod.POST, "/api/auth/register", null);
        invoke(exchange, forwarded);
        assertEquals(1, forwarded.get());
        assertNull(exchange.getResponse().getStatusCode());
    }

    @Test
    void protectedEndpointWithoutTokenReturns401() {
        AtomicInteger forwarded = new AtomicInteger();
        MockServerWebExchange exchange = exchange(HttpMethod.GET, "/api/campaigns", null);
        invoke(exchange, forwarded);
        assertEquals(0, forwarded.get());
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void expiredTokenReturns401() {
        AtomicInteger forwarded = new AtomicInteger();
        MockServerWebExchange exchange = exchange(
                HttpMethod.GET, "/api/campaigns", token("CONTRIBUTOR", Instant.now().minusSeconds(1)));
        invoke(exchange, forwarded);
        assertEquals(0, forwarded.get());
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void contributorCannotCallAdminEndpoint() {
        AtomicInteger forwarded = new AtomicInteger();
        MockServerWebExchange exchange = exchange(
                HttpMethod.GET, "/api/admin/users", token("CONTRIBUTOR", Instant.now().plusSeconds(300)));
        invoke(exchange, forwarded);
        assertEquals(0, forwarded.get());
        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
    }

    @Test
    void creatorCanCreateCampaign() {
        AtomicInteger forwarded = new AtomicInteger();
        MockServerWebExchange exchange = exchange(
                HttpMethod.POST, "/api/campaigns", token("CREATOR", Instant.now().plusSeconds(300)));
        invoke(exchange, forwarded);
        assertEquals(1, forwarded.get());
        assertNull(exchange.getResponse().getStatusCode());
    }
    @Test
    void deactivatedAccountCannotUseAnExistingToken() {
        filter = new JwtGatewayFilter(SECRET, (userId, bearer) -> Mono.just(false));
        AtomicInteger forwarded = new AtomicInteger();
        MockServerWebExchange exchange = exchange(
                HttpMethod.GET, "/api/campaigns", token("CONTRIBUTOR", Instant.now().plusSeconds(300)));
        invoke(exchange, forwarded);
        assertEquals(0, forwarded.get());
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void gatewayFailsClosedWhenAccountStatusCannotBeChecked() {
        filter = new JwtGatewayFilter(SECRET,
                (userId, bearer) -> Mono.error(new IllegalStateException("Auth Service is unavailable")));
        AtomicInteger forwarded = new AtomicInteger();
        MockServerWebExchange exchange = exchange(
                HttpMethod.GET, "/api/campaigns", token("CONTRIBUTOR", Instant.now().plusSeconds(300)));
        invoke(exchange, forwarded);
        assertEquals(0, forwarded.get());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exchange.getResponse().getStatusCode());
    }
    private void invoke(ServerWebExchange exchange, AtomicInteger forwarded) {
        filter.filter(exchange, ignored -> {
            forwarded.incrementAndGet();
            return Mono.empty();
        }).block();
    }

    private MockServerWebExchange exchange(HttpMethod method, String path, String bearerToken) {
        MockServerHttpRequest.BaseBuilder<?> builder = MockServerHttpRequest.method(method, URI.create(path));
        if (bearerToken != null) builder.header("Authorization", "Bearer " + bearerToken);
        return MockServerWebExchange.from(builder.build());
    }

    private String token(String role, Instant expiresAt) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject("12")
                .claim("role", role)
                .issuedAt(Date.from(now.minusSeconds(5)))
                .expiration(Date.from(expiresAt))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
