package com.northstar.northstar_api.model;

public record UpdateAssignmentRequest(
        Long caseworkerId,
        String changedBy,
        String notes
) {}