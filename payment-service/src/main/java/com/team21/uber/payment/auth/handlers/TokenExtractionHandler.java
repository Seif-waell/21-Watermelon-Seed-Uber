package com.team21.uber.payment.auth.handlers;

import com.team21.uber.payment.auth.AuthContext;
import com.team21.uber.payment.auth.AuthHandler;
import jakarta.servlet.http.HttpServletResponse;

public class TokenExtractionHandler extends AuthHandler {

    @Override
    public boolean handle(AuthContext ctx) {
        String authHeader = ctx.getRequest().getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            ctx.getResponse().setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        String token = authHeader.substring(7).trim();
        if (token.isBlank()) {
            ctx.getResponse().setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }

        ctx.setToken(token);
        return next == null || next.handle(ctx);
    }
}