package com.team21.uber.ride.auth.handlers;

import com.team21.uber.ride.auth.AuthContext;
import com.team21.uber.ride.auth.AuthHandler;
import com.team21.uber.ride.auth.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SignatureValidationHandler extends AuthHandler {

    private static final Logger log = LoggerFactory.getLogger(SignatureValidationHandler.class);

    private final JwtService jwtService;

    public SignatureValidationHandler(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doHandle(AuthContext ctx) {
        try {
            var claims = jwtService.parse(ctx.getToken());
            ctx.setUserId(((Number) claims.get("uid")).longValue());
            ctx.setEmail(claims.getSubject());
            ctx.setRole((String) claims.get("role"));

        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            ctx.fail(HttpServletResponse.SC_UNAUTHORIZED, "Token expired");

        } catch (io.jsonwebtoken.security.SignatureException e) {
            ctx.fail(HttpServletResponse.SC_UNAUTHORIZED, "Invalid signature");

        } catch (io.jsonwebtoken.JwtException e) {
            log.warn("JWT parse failed: {}", e.getMessage());
            ctx.fail(HttpServletResponse.SC_UNAUTHORIZED, "Invalid token");

        } catch (Exception e) {
            // Log the full stack trace so the real cause is visible in docker logs
            log.error("Unexpected token processing error: {}", e.getMessage(), e);
            ctx.fail(HttpServletResponse.SC_UNAUTHORIZED, "Token processing error");
        }
    }
}