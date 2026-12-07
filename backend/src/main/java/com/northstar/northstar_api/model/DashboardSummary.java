package com.northstar.northstar_api.model;

import java.util.List;

public record DashboardSummary(
        long totalApplications,
        long unassignedApplications,
        List<StatusCount> applicationsByStatus,
        List<CaseworkerWorkload> workloadByCaseworker
) {}