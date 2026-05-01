package com.team21.uber.payment.auth;

public abstract class AuthHandler {

    protected AuthHandler next;

    public AuthHandler setNext(AuthHandler next) {
        this.next = next;
        return next;
    }

    public abstract boolean handle(AuthContext ctx);
}