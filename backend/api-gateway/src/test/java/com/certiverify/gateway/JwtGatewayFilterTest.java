package com.certiverify.gateway;

import com.certiverify.gateway.security.JwtGatewayFilter;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for the gateway JWT check (no running services needed). */
class JwtGatewayFilterTest {

    private static final String SECRET = "gateway-test-secret-gateway-test-secret-gateway-1234";
    private final JwtGatewayFilter filter = new JwtGatewayFilter(SECRET);

    private boolean passes(MockServerHttpRequest request) {
        AtomicBoolean called = new AtomicBoolean(false);
        GatewayFilterChain chain = exchange -> {
            called.set(true);
            return Mono.empty();
        };
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        filter.filter(exchange, chain).block();
        if (!called.get()) {
            assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }
        return called.get();
    }

    private String token(String role, long secondsValid) {
        return Jwts.builder().subject("1").claim("role", role).issuedAt(new Date())
                .expiration(Date.from(Instant.now().plusSeconds(secondsValid)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8))).compact();
    }

    @Test
    void publicPathsPassWithoutToken() {
        assertThat(passes(MockServerHttpRequest.post("/auth/login").build())).isTrue();
        assertThat(passes(MockServerHttpRequest.post("/auth/register").build())).isTrue();
        assertThat(passes(MockServerHttpRequest.get("/verify/CV-0123456789ABCDEF").build())).isTrue();
    }

    @Test
    void protectedPathWithoutTokenIs401() {
        assertThat(passes(MockServerHttpRequest.get("/applications/my").build())).isFalse();
        assertThat(passes(MockServerHttpRequest.post("/verify/CV-0123456789ABCDEF").build())).isFalse();
    }

    @Test
    void validTokenPassesAndExpiredOrForeignTokenFails() {
        assertThat(passes(MockServerHttpRequest.get("/applications/my")
                .header("Authorization", "Bearer " + token("INSTITUTION", 600)).build())).isTrue();
        assertThat(passes(MockServerHttpRequest.get("/applications/my")
                .header("Authorization", "Bearer " + token("INSTITUTION", -60)).build())).isFalse();
        assertThat(passes(MockServerHttpRequest.get("/applications/my")
                .header("Authorization", "Bearer " + token("HACKER", 600)).build())).isFalse();
    }
}
