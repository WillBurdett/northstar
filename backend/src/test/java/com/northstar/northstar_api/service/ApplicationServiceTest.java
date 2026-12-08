package com.northstar.northstar_api.service;

import com.northstar.northstar_api.model.*;
import com.northstar.northstar_api.repository.ApplicationRepository;
import com.northstar.northstar_api.repository.ApplicationHistoryRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApplicationServiceTest {

    private ApplicationRepository applicationRepository;
    private ApplicationHistoryRepository applicationHistoryRepository;
    private ApplicationService applicationService;

    @BeforeEach
    void setUp() {
        applicationRepository = mock(ApplicationRepository.class);
        applicationHistoryRepository = mock(ApplicationHistoryRepository.class);

        applicationService = new ApplicationService(
                applicationRepository,
                applicationHistoryRepository
        );
    }

    @Nested
    class StatusUpdate {

        @Test
        void shouldUpdateStatusWhenTransitionIsValid() {
            String reference = "NS-1001";

            UpdateStatusRequest request = new UpdateStatusRequest(
                    "ASSIGNED", "Manager", "Assigning application"
            );

            when(applicationRepository.findStatusForUpdate(reference))
                    .thenReturn("SUBMITTED");

            applicationService.updateStatus(reference, request);

            verify(applicationRepository).updateStatus(reference, "ASSIGNED");

            verify(applicationHistoryRepository).insertStatusChange(
                    reference,
                    "SUBMITTED",
                    "ASSIGNED",
                    "Manager",
                    "Assigning application"
            );
        }

        @Test
        void shouldRejectInvalidStatusTransition() {
            String reference = "NS-1001";

            UpdateStatusRequest request = new UpdateStatusRequest(
                    "COMPLETED", "Manager", "Invalid transition"
            );

            when(applicationRepository.findStatusForUpdate(reference))
                    .thenReturn("SUBMITTED");

            assertThrows(
                    ResponseStatusException.class,
                    () -> applicationService.updateStatus(reference, request)
            );

            verify(applicationRepository, never())
                    .updateStatus(anyString(), anyString());

            verifyNoInteractions(applicationHistoryRepository);
        }

        @Test
        void shouldRejectStatusUpdateWhenApplicationDoesNotExist() {
            String reference = "NS-9999";

            UpdateStatusRequest request = new UpdateStatusRequest(
                    "ASSIGNED", "Manager", null
            );

            when(applicationRepository.findStatusForUpdate(reference))
                    .thenThrow(new EmptyResultDataAccessException(1));

            assertThrows(
                    ResponseStatusException.class,
                    () -> applicationService.updateStatus(reference, request)
            );

            verify(applicationRepository, never())
                    .updateStatus(anyString(), anyString());
        }
    }

    @Nested
    class AssignmentUpdate {

        @Test
        void shouldAssignCaseworkerToUnassignedApplication() {
            String reference = "NS-1001";

            UpdateAssignmentRequest request = new UpdateAssignmentRequest(
                    1L, "Manager", "Initial assignment"
            );

            ApplicationAssignment application = new ApplicationAssignment(
                    1L, "SUBMITTED", null
            );

            when(applicationRepository.findAssignmentForUpdate(reference))
                    .thenReturn(application);

            when(applicationRepository.isActiveCaseworker(1L))
                    .thenReturn(true);

            applicationService.updateAssignment(reference, request);

            verify(applicationRepository).updateAssignment(
                    reference, 1L, "ASSIGNED"
            );

            verify(applicationHistoryRepository).insertAssignmentChange(
                    reference,
                    "ASSIGNED",
                    "SUBMITTED",
                    "ASSIGNED",
                    null,
                    1L,
                    "Manager",
                    "Initial assignment"
            );
        }

        @Test
        void shouldReassignCaseworkerWithoutChangingStatus() {
            String reference = "NS-1001";

            UpdateAssignmentRequest request = new UpdateAssignmentRequest(
                    2L, "Manager", "Reassignment"
            );

            ApplicationAssignment application = new ApplicationAssignment(
                    1L, "IN_PROGRESS", 1L
            );

            when(applicationRepository.findAssignmentForUpdate(reference))
                    .thenReturn(application);

            when(applicationRepository.isActiveCaseworker(2L))
                    .thenReturn(true);

            applicationService.updateAssignment(reference, request);

            verify(applicationRepository).updateAssignment(
                    reference, 2L, "IN_PROGRESS"
            );

            verify(applicationHistoryRepository).insertAssignmentChange(
                    reference,
                    "REASSIGNED",
                    null,
                    null,
                    1L,
                    2L,
                    "Manager",
                    "Reassignment"
            );
        }

        @Test
        void shouldRejectAssignmentToInactiveCaseworker() {
            String reference = "NS-1001";

            UpdateAssignmentRequest request = new UpdateAssignmentRequest(
                    2L, "Manager", null
            );

            ApplicationAssignment application = new ApplicationAssignment(
                    1L, "SUBMITTED", null
            );

            when(applicationRepository.findAssignmentForUpdate(reference))
                    .thenReturn(application);

            when(applicationRepository.isActiveCaseworker(2L))
                    .thenReturn(false);

            assertThrows(
                    ResponseStatusException.class,
                    () -> applicationService.updateAssignment(reference, request)
            );

            verify(applicationRepository, never())
                    .updateAssignment(anyString(), anyLong(), anyString());

            verifyNoInteractions(applicationHistoryRepository);
        }

        @Test
        void shouldRejectAssignmentWhenApplicationDoesNotExist() {
            String reference = "NS-9999";

            UpdateAssignmentRequest request = new UpdateAssignmentRequest(
                    1L, "Manager", null
            );

            when(applicationRepository.findAssignmentForUpdate(reference))
                    .thenThrow(new EmptyResultDataAccessException(1));

            assertThrows(
                    ResponseStatusException.class,
                    () -> applicationService.updateAssignment(reference, request)
            );

            verify(applicationRepository, never())
                    .updateAssignment(anyString(), anyLong(), anyString());
        }
    }

    @Nested
    class ApplicationCreation {

        @Test
        void shouldCreateApplicationAndRecordHistory() {
            CreateApplicationRequest request = new CreateApplicationRequest(
                    1L, 1L, 1L, "Admin", "New application"
            );

            when(applicationRepository.applicantExists(1L))
                    .thenReturn(true);

            when(applicationRepository.propertyExists(1L))
                    .thenReturn(true);

            when(applicationRepository.applicationTypeExists(1L))
                    .thenReturn(true);

            when(applicationRepository.findNextReferenceNumber())
                    .thenReturn(1011);

            when(applicationRepository.createApplication(
                    "NS-1011", 1L, 1L, 1L
            )).thenReturn(42L);

            String result = applicationService.createApplication(request);

            assertEquals("NS-1011", result);

            verify(applicationHistoryRepository).insertCreatedEvent(
                    42L, "Admin", "New application"
            );
        }

        @Test
        void shouldRejectCreationWhenApplicantDoesNotExist() {
            CreateApplicationRequest request = new CreateApplicationRequest(
                    999L, 1L, 1L, "Admin", null
            );

            when(applicationRepository.applicantExists(999L))
                    .thenReturn(false);

            assertThrows(
                    IllegalArgumentException.class,
                    () -> applicationService.createApplication(request)
            );

            verify(applicationRepository, never())
                    .createApplication(anyString(), anyLong(), anyLong(), anyLong());

            verifyNoInteractions(applicationHistoryRepository);
        }
    }
}
