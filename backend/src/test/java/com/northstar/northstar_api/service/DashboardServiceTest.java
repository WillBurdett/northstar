package com.northstar.northstar_api.service;

import com.northstar.northstar_api.model.*;
import com.northstar.northstar_api.repository.DashboardRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DashboardServiceTest {

    private DashboardRepository dashboardRepository;
    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        dashboardRepository = mock(DashboardRepository.class);
        dashboardService = new DashboardService(dashboardRepository);
    }

    @Test
    void shouldReturnDashboardSummary() {
        List<StatusCount> statusCounts = List.of(
                new StatusCount("SUBMITTED", 2L),
                new StatusCount("ASSIGNED", 3L),
                new StatusCount("IN_PROGRESS", 1L)
        );

        List<CaseworkerWorkload> workload = List.of(
                mock(CaseworkerWorkload.class)
        );

        when(dashboardRepository.countTotalApplications()).thenReturn(6L);
        when(dashboardRepository.countUnassignedApplications()).thenReturn(2L);
        when(dashboardRepository.countApplicationsByStatus()).thenReturn(statusCounts);
        when(dashboardRepository.countApplicationsByCaseworker()).thenReturn(workload);

        DashboardSummary result = dashboardService.getDashboardSummary();

        assertEquals(6L, result.totalApplications());
        assertEquals(2L, result.unassignedApplications());
        assertEquals(workload, result.workloadByCaseworker());
    }

    @Test
    void shouldIncludeAllStatusesEvenWhenCountIsZero() {
        when(dashboardRepository.countTotalApplications()).thenReturn(0L);
        when(dashboardRepository.countUnassignedApplications()).thenReturn(0L);
        when(dashboardRepository.countApplicationsByStatus())
                .thenReturn(List.of());
        when(dashboardRepository.countApplicationsByCaseworker())
                .thenReturn(List.of());

        DashboardSummary result = dashboardService.getDashboardSummary();

        assertEquals(6, result.applicationsByStatus().size());

        Map<String, Long> counts = result.applicationsByStatus().stream()
                .collect(Collectors.toMap(
                        StatusCount::status,
                        StatusCount::count
                ));

        assertEquals(0L, counts.get("SUBMITTED"));
        assertEquals(0L, counts.get("ASSIGNED"));
        assertEquals(0L, counts.get("IN_PROGRESS"));
        assertEquals(0L, counts.get("AWAITING_INFORMATION"));
        assertEquals(0L, counts.get("COMPLETED"));
        assertEquals(0L, counts.get("REJECTED"));
    }

    @Test
    void shouldPreserveCountsReturnedByDatabase() {
        when(dashboardRepository.countTotalApplications()).thenReturn(5L);
        when(dashboardRepository.countUnassignedApplications()).thenReturn(1L);
        when(dashboardRepository.countApplicationsByStatus())
                .thenReturn(List.of(
                        new StatusCount("SUBMITTED", 3L),
                        new StatusCount("COMPLETED", 2L)
                ));
        when(dashboardRepository.countApplicationsByCaseworker())
                .thenReturn(List.of());

        DashboardSummary result = dashboardService.getDashboardSummary();

        Map<String, Long> counts = result.applicationsByStatus().stream()
                .collect(Collectors.toMap(
                        StatusCount::status,
                        StatusCount::count
                ));

        assertEquals(3L, counts.get("SUBMITTED"));
        assertEquals(2L, counts.get("COMPLETED"));
        assertEquals(0L, counts.get("REJECTED"));
    }
}
