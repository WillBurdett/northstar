package com.northstar.northstar_api.service;

import com.northstar.northstar_api.exception.ResourceNotFoundException;
import com.northstar.northstar_api.model.Application;
import com.northstar.northstar_api.model.Caseworker;
import com.northstar.northstar_api.repository.ApplicationRepository;
import com.northstar.northstar_api.repository.CaseworkerRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CaseworkerServiceTest {

    private ApplicationRepository applicationRepository;
    private CaseworkerRepository caseworkerRepository;
    private CaseworkerService caseworkerService;

    @BeforeEach
    void setUp() {
        applicationRepository = mock(ApplicationRepository.class);
        caseworkerRepository = mock(CaseworkerRepository.class);

        caseworkerService = new CaseworkerService(
                applicationRepository,
                caseworkerRepository
        );
    }

    @Test
    void shouldReturnAllCaseworkers() {
        List<Caseworker> caseworkers = List.of(
                mock(Caseworker.class),
                mock(Caseworker.class)
        );

        when(caseworkerRepository.findAll()).thenReturn(caseworkers);

        List<Caseworker> result = caseworkerService.getAllCaseworkers();

        assertEquals(caseworkers, result);
        verify(caseworkerRepository).findAll();
    }

    @Test
    void shouldReturnApplicationsForExistingCaseworker() {
        Long caseworkerId = 1L;
        List<Application> applications = List.of(mock(Application.class));

        when(caseworkerRepository.existsById(caseworkerId)).thenReturn(true);
        when(applicationRepository.findByCaseworkerId(caseworkerId))
                .thenReturn(applications);

        List<Application> result =
                caseworkerService.getApplicationsForCaseworker(caseworkerId);

        assertEquals(applications, result);
        verify(applicationRepository).findByCaseworkerId(caseworkerId);
    }

    @Test
    void shouldReturnEmptyListWhenCaseworkerHasNoApplications() {
        Long caseworkerId = 3L;

        when(caseworkerRepository.existsById(caseworkerId)).thenReturn(true);
        when(applicationRepository.findByCaseworkerId(caseworkerId))
                .thenReturn(List.of());

        List<Application> result =
                caseworkerService.getApplicationsForCaseworker(caseworkerId);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldThrowExceptionWhenCaseworkerDoesNotExist() {
        Long caseworkerId = 999L;

        when(caseworkerRepository.existsById(caseworkerId)).thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> caseworkerService.getApplicationsForCaseworker(caseworkerId)
        );

        verify(applicationRepository, never()).findByCaseworkerId(any());
    }
}
