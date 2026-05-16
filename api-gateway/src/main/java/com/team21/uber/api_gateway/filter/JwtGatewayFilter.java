package com.team21.uber.api_gateway.filter;

import com.team21.uber.api_gateway.auth.JwtValidator;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class JwtGatewayFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtGatewayFilter.class);

    private final JwtValidator jwtValidator;

    public JwtGatewayFilter(JwtValidator jwtValidator) {
        this.jwtValidator = jwtValidator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        // ✅ Public routes — no token needed
        if (path.startsWith("/api/auth/")) {
            String correlationId = UUID.randomUUID().toString();
            filterChain.doFilter(
                    new CorrelationRequestWrapper(request, correlationId),
                    response
            );
            return;
        }

        // 🔍 All other routes need a Bearer token
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or malformed Authorization header for path: {}", path);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("Missing or invalid Authorization header");
            return;
        }

        String token = authHeader.substring(7);

        try {
            // 🔐 Validate token
            Claims claims = jwtValidator.validate(token);

            String userId = claims.get("uid", Long.class).toString();
            String role   = claims.get("role", String.class);
            String correlationId = request.getHeader("X-Correlation-ID");
            if (correlationId == null) {
                correlationId = UUID.randomUUID().toString();
            }

            // ✅ Stamp the request with user identity and forward
            MutableHttpServletRequest mutated = new MutableHttpServletRequest(request);
            mutated.putHeader("X-User-Id",        userId);
            mutated.putHeader("X-User-Role",       role);
            mutated.putHeader("X-Correlation-ID",  correlationId);

            filterChain.doFilter(mutated, response);

        } catch (JwtException e) {
            log.warn("Invalid JWT for path {}: {}", path, e.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("Invalid or expired token");
        }
    }
}