package com.northstar.northstar_api.model;

public record Caseworker(
        Long id,
        String fullName,
        String email,
        boolean active
) {}