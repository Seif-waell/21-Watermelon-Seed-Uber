package com.team21.uber.payment.auth;

import com.team21.uber.payment.auth.handlers.RoleAuthorizationHandler;
import com.team21.uber.payment.auth.handlers.SignatureValidationHandler;
import com.team21.uber.payment.auth.handlers.TokenExtractionHandler;
import com.team21.uber.payment.auth.handlers.UserLoaderHandler;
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
    private final JdbcTemplate jdbcTemplate;

    public JwtAuthenticationFilter(JwtService jwtService, JdbcTemplate jdbcTemplate) {
        this.jwtService = jwtService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.equals("/api/payments/health")
                || path.startsWith("/actuator")
                || path.equals("/error");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        // Build the Chain of Responsibility
        AuthHandler tokenExtraction = new TokenExtractionHandler();
        AuthHandler signatureValidation = new SignatureValidationHandler(jwtService);
        AuthHandler userLoader = new UserLoaderHandler(jdbcTemplate);
        AuthHandler roleAuth = new RoleAuthorizationHandler(null); // USER level - any role

        tokenExtraction.setNext(signatureValidation);
        signatureValidation.setNext(userLoader);
        userLoader.setNext(roleAuth);

        AuthContext ctx = new AuthContext(request, response);
        boolean success = tokenExtraction.handle(ctx);

        if (success) {
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(
                            ctx.getEmail(),
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + ctx.getRole()))
                    );
            SecurityContextHolder.getContext().setAuthentication(authToken);
            filterChain.doFilter(request, response);
        }
    }
}