package com.northstar.northstar_api.model;

public record ApplicationAssignment(
        Long applicationId,
        String status,
        Long caseworkerId
) {}