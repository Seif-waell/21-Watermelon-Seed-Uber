package com.team21.uber.contracts.dto;

import java.util.Map;

public record UserDTO(
        Long id,
        String name,
        String email,
        String phone,
        String role,
        String status,
        Map<String, Object> preferences
) {}
