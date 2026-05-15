package com.team21.uber.user.events;

public record UserRegisteredEvent(Long userId, String email, String role) {}

