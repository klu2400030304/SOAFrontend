package com.certiverify.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Set;

/**
 * Runs for every request that passes through the gateway.
 * Public paths are let through. Every other path needs a valid, unexpired JWT,
 * otherwise the gateway answers 401 itself and the request never reaches a service.
 * (Each service checks the token and the role again.)
 */
@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {

    private static final Set<String> PUBLIC_POST = Set.of("/auth/register", "/auth/login");
    private static final Set<String> ROLES = Set.of("INSTITUTION", "ADMIN");

    private final SecretKey key;

    public JwtGatewayFilter(@Value("${security.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        if (isPublic(method, path)) {
            return chain.filter(exchange);
        }

        String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return reject(exchange, "Please log in. A token is required.");
        }
        try {
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(header.substring(7)).getPayload();
            Object role = claims.get("role");
            if (role == null || !ROLES.contains(role.toString())) {
                return reject(exchange, "Token has no valid role.");
            }
        } catch (JwtException | IllegalArgumentException e) {
            return reject(exchange, "Your session is invalid or has expired. Please log in again.");
        }
        return chain.filter(exchange);
    }

    private boolean isPublic(HttpMethod method, String path) {
        if (HttpMethod.OPTIONS.equals(method)) {
            return true; // CORS preflight
        }
        if (HttpMethod.POST.equals(method) && PUBLIC_POST.contains(path)) {
            return true;
        }
        if (HttpMethod.GET.equals(method) && path.startsWith("/verify/")) {
            return true;
        }
        return path.equals("/actuator/health") || path.equals("/actuator/info");
    }

    private Mono<Void> reject(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String json = "{\"timestamp\":\"" + Instant.now() + "\",\"status\":401,\"error\":\"Unauthorized\","
                + "\"message\":\"" + message + "\",\"path\":\"" + exchange.getRequest().getURI().getPath()
                .replace("\"", "") + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100; // run before routing
    }
}
