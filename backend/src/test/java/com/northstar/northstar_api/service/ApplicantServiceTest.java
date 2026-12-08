package com.northstar.northstar_api.service;

import com.northstar.northstar_api.exception.ResourceNotFoundException;
import com.northstar.northstar_api.model.Application;
import com.northstar.northstar_api.repository.ApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApplicantServiceTest {

    private ApplicationRepository applicationRepository;
    private ApplicantService applicantService;

    @BeforeEach
    void setUp() {
        applicationRepository = mock(ApplicationRepository.class);
        applicantService = new ApplicantService(applicationRepository);
    }

    @Test
    void shouldReturnApplicationsForExistingApplicant() {
        Long applicantId = 1L;
        List<Application> applications = List.of(mock(Application.class));

        when(applicationRepository.applicantExists(applicantId))
                .thenReturn(true);
        when(applicationRepository.findByApplicantId(applicantId))
                .thenReturn(applications);

        List<Application> result =
                applicantService.getApplicationsForApplicant(applicantId);

        assertEquals(applications, result);
        verify(applicationRepository).findByApplicantId(applicantId);
    }

    @Test
    void shouldReturnEmptyListWhenApplicantHasNoApplications() {
        Long applicantId = 3L;

        when(applicationRepository.applicantExists(applicantId))
                .thenReturn(true);
        when(applicationRepository.findByApplicantId(applicantId))
                .thenReturn(List.of());

        List<Application> result =
                applicantService.getApplicationsForApplicant(applicantId);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldThrowExceptionWhenApplicantDoesNotExist() {
        Long applicantId = 999L;

        when(applicationRepository.applicantExists(applicantId))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> applicantService.getApplicationsForApplicant(applicantId)
        );

        verify(applicationRepository, never()).findByApplicantId(any());
    }
}
