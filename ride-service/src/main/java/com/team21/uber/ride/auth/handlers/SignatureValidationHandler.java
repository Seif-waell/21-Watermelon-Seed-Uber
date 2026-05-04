package com.team21.uber.ride.auth.handlers;

import com.team21.uber.ride.auth.AuthContext;
import com.team21.uber.ride.auth.AuthHandler;
import com.team21.uber.ride.auth.JwtService;
import jakarta.servlet.http.HttpServletResponse;

public class SignatureValidationHandler extends AuthHandler {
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
        } catch (Exception e) {
            ctx.fail(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token");
        }
    }
}
