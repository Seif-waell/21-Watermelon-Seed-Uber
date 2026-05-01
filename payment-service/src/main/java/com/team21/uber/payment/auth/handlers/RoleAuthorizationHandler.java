package com.team21.uber.payment.auth.handlers;

import com.team21.uber.payment.auth.AuthContext;
import com.team21.uber.payment.auth.AuthHandler;
import jakarta.servlet.http.HttpServletResponse;

public class RoleAuthorizationHandler extends AuthHandler {

    private final String requiredRole;

    public RoleAuthorizationHandler(String requiredRole) {
        this.requiredRole = requiredRole;
    }

    @Override
    public boolean handle(AuthContext ctx) {
        if (requiredRole != null && !requiredRole.equals(ctx.getRole())) {
            ctx.getResponse().setStatus(HttpServletResponse.SC_FORBIDDEN);
            return false;
        }
        return true;
    }
}