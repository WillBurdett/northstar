package com.northstar.northstar_api.service;

import com.northstar.northstar_api.model.CaseworkerWorkload;
import com.northstar.northstar_api.model.DashboardSummary;
import com.northstar.northstar_api.model.StatusCount;
import com.northstar.northstar_api.repository.DashboardRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private static final List<String> ALL_STATUSES = List.of(
            "SUBMITTED",
            "ASSIGNED",
            "IN_PROGRESS",
            "AWAITING_INFORMATION",
            "COMPLETED",
            "REJECTED"
    );

    private final DashboardRepository dashboardRepository;

    public DashboardService(DashboardRepository dashboardRepository) {
        this.dashboardRepository = dashboardRepository;
    }

    public DashboardSummary getDashboardSummary() {

        long totalApplications =
                dashboardRepository.countTotalApplications();

        long unassignedApplications =
                dashboardRepository.countUnassignedApplications();

        List<StatusCount> databaseStatusCounts =
                dashboardRepository.countApplicationsByStatus();

        List<CaseworkerWorkload> workload =
                dashboardRepository.countApplicationsByCaseworker();

        // Convert the database results into a map for easy lookup
        Map<String, Long> countsByStatus = databaseStatusCounts.stream()
                .collect(Collectors.toMap(
                        StatusCount::status,
                        StatusCount::count
                ));

        // Include every possible status, even when its count is zero
        List<StatusCount> completeStatusCounts = ALL_STATUSES.stream()
                .map(status -> new StatusCount(
                        status,
                        countsByStatus.getOrDefault(status, 0L)
                ))
                .toList();

        return new DashboardSummary(
                totalApplications,
                unassignedApplications,
                completeStatusCounts,
                workload
        );
    }
}