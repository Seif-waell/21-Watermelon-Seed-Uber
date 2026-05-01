package com.team21.uber.location.auth;

import com.team21.uber.location.auth.handlers.RoleAuthorizationHandler;
import com.team21.uber.location.auth.handlers.SignatureValidationHandler;
import com.team21.uber.location.auth.handlers.TokenExtractionHandler;
import com.team21.uber.location.auth.handlers.UserLoaderHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final JdbcTemplate jdbc;

    public JwtAuthenticationFilter(JwtService jwtService, JdbcTemplate jdbc) {
        this.jwtService = jwtService;
        this.jdbc = jdbc;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/api/auth/")
                || path.startsWith("/actuator/")
                || path.endsWith("/health");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || authHeader.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }
        AuthContext ctx = new AuthContext(request);
        AuthHandler head = new TokenExtractionHandler();
        head.setNext(new SignatureValidationHandler(jwtService))
            .setNext(new UserLoaderHandler(jdbc))
            .setNext(new RoleAuthorizationHandler());
        head.handle(ctx);
        if (ctx.hasError()) {
            boolean enforce = Boolean.parseBoolean(System.getenv().getOrDefault("ENFORCE_AUTH", "false"));
            if (enforce) {
                response.setStatus(ctx.getErrorStatus());
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"" + ctx.getErrorMessage() + "\"}");
                return;
            }
            filterChain.doFilter(request, response);
            return;
        }
        var auth = new UsernamePasswordAuthenticationToken(
                ctx.getUserId(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + (ctx.getRole() == null ? "RIDER" : ctx.getRole()))));
        SecurityContextHolder.getContext().setAuthentication(auth);
        filterChain.doFilter(request, response);
    }
}
