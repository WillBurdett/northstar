package com.northstar.northstar_api.model;

public record UpdateStatusRequest(
        String newStatus,
        String changedBy,
        String notes
) {}
