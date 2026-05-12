package com.team21.uber.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * M3 §9 — single point of JWT validation. Per-service auth chains read injected headers
 * instead of re-validating tokens.
 *
 *  - Allow public routes (auth, health) without JWT.
 *  - Otherwise: extract Bearer token, verify HS256 signature, decode claims.
 *  - Inject X-User-Id, X-User-Role, X-Correlation-ID downstream.
 *  - Strip any inbound spoof headers (no client can pre-set X-User-*).
 */
@Component
public class JwtAuthGatewayFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthGatewayFilter.class);

    public static final String HDR_USER_ID       = "X-User-Id";
    public static final String HDR_USER_ROLE     = "X-User-Role";
    public static final String HDR_CORRELATION   = "X-Correlation-ID";
    public static final String HDR_INTERNAL_CALL = "X-Internal-Caller";

    // Public path prefixes — no JWT required.
    private static final List<String> PUBLIC_PREFIXES = List.of(
            "/api/auth/",
            "/api/users/register",
            "/api/users/login",
            "/actuator/health",
            "/actuator/info"
    );

    private final SecretKey signingKey;

    public JwtAuthGatewayFilter(@Value("${jwt.secret}") String secret) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override public int getOrder() { return -100; }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest req = exchange.getRequest();
        String path = req.getURI().getPath();

        // Strip inbound spoof headers regardless.
        ServerHttpRequest.Builder mut = req.mutate()
                .headers(h -> {
                    h.remove(HDR_USER_ID);
                    h.remove(HDR_USER_ROLE);
                    h.remove(HDR_INTERNAL_CALL);
                });

        // Correlation ID — preserve if provided, else generate.
        String correlationId = req.getHeaders().getFirst(HDR_CORRELATION);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
            mut.header(HDR_CORRELATION, correlationId);
        }

        // Public path bypass.
        for (String prefix : PUBLIC_PREFIXES) {
            if (path.startsWith(prefix)) {
                return chain.filter(exchange.mutate().request(mut.build()).build());
            }
        }

        // Require Bearer token for protected routes.
        String auth = req.getHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            return unauthorized(exchange, "Missing Bearer token");
        }
        String token = auth.substring("Bearer ".length()).trim();

        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload();
        } catch (Exception ex) {
            log.warn("JWT validation failed: {}", ex.toString());
            return unauthorized(exchange, "Invalid or expired token");
        }

        Object uidObj = claims.get("uid");
        String uid    = uidObj == null ? null : uidObj.toString();
        Object roleObj = claims.get("role");
        String role    = roleObj == null ? null : roleObj.toString();

        if (uid != null) mut.header(HDR_USER_ID, uid);
        if (role != null) mut.header(HDR_USER_ROLE, role);

        return chain.filter(exchange.mutate().request(mut.build()).build());
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String reason) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        byte[] bytes = ("{\"error\":\"" + reason + "\"}").getBytes(StandardCharsets.UTF_8);
        DataBuffer buf = exchange.getResponse().bufferFactory().wrap(bytes);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json");
        return exchange.getResponse().writeWith(Mono.just(buf));
    }
}
