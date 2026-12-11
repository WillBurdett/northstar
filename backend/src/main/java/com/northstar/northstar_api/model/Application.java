package com.northstar.northstar_api.model;

import java.time.OffsetDateTime;

public record Application(
        Long id,
        String reference,
        String applicantName,
        String titleNumber,
        String address,
        String applicationType,
        String status,
        Long assignedCaseworkerId,
        String assignedCaseworker,
        OffsetDateTime submittedAt,
        OffsetDateTime updatedAt
) {}
