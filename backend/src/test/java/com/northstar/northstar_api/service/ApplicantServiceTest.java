package com.northstar.northstar_api.service;

import com.northstar.northstar_api.exception.ResourceNotFoundException;
import com.northstar.northstar_api.repository.ApplicationRepository;
import com.northstar.northstar_api.repository.LookupRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ApplicantServiceTest {

    private ApplicationRepository applicationRepository;
    private LookupRepository lookupRepository;
    private ApplicantService applicantService;

    @BeforeEach
    void setUp() {
        applicationRepository = mock(ApplicationRepository.class);
        lookupRepository = mock(LookupRepository.class);

        applicantService = new ApplicantService(
                applicationRepository,
                lookupRepository
        );
    }

    @Test
    void shouldThrowExceptionWhenApplicantDoesNotExist() {
        when(applicationRepository.applicantExists(999L))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> applicantService.getApplicationsForApplicant(999L)
        );

        verify(applicationRepository).applicantExists(999L);
        verify(applicationRepository, never()).findByApplicantId(999L);
    }
}