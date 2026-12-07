package com.northstar.northstar_api.service;

import java.util.Map;
import java.util.Set;

public final class StatusTransitionRules {

    private StatusTransitionRules() {}

    private static final Map<String, Set<String>> ALLOWED_TRANSITIONS =
            Map.of(
                    "SUBMITTED", Set.of("ASSIGNED"),
                    "ASSIGNED", Set.of("IN_PROGRESS"),
                    "IN_PROGRESS", Set.of(
                            "AWAITING_INFORMATION", "COMPLETED", "REJECTED"
                    ),
                    "AWAITING_INFORMATION", Set.of(
                            "IN_PROGRESS", "REJECTED"
                    ),
                    "COMPLETED", Set.of(),
                    "REJECTED", Set.of()
            );

    public static boolean isAllowed(String currentStatus, String newStatus) {
        return ALLOWED_TRANSITIONS
                .getOrDefault(currentStatus, Set.of())
                .contains(newStatus);
    }
}
