package com.northstar.northstar_api.model;

import java.time.OffsetDateTime;

public record ApplicationHistory(
        Long id,
        String eventType,
        String previousStatus,
        String newStatus,
        String previousCaseworker,
        String newCaseworker,
        String changedBy,
        OffsetDateTime changedAt,
        String notes
) {}
