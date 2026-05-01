package com.team21.uber.payment.auth.handlers;

import com.team21.uber.payment.auth.AuthContext;
import com.team21.uber.payment.auth.AuthHandler;
import com.team21.uber.payment.auth.JwtService;
import jakarta.servlet.http.HttpServletResponse;

public class SignatureValidationHandler extends AuthHandler {

    private final JwtService jwtService;

    public SignatureValidationHandler(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public boolean handle(AuthContext ctx) {
        if (!jwtService.isTokenValid(ctx.getToken())) {
            ctx.getResponse().setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        ctx.setEmail(jwtService.extractEmail(ctx.getToken()));
        ctx.setRole(jwtService.extractRole(ctx.getToken()));
        ctx.setUserId(jwtService.extractUserId(ctx.getToken()));

        return next == null || next.handle(ctx);
    }
}