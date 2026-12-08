package com.northstar.northstar_api.service;

import com.northstar.northstar_api.exception.ResourceNotFoundException;
import com.northstar.northstar_api.model.*;
import com.northstar.northstar_api.repository.ApplicationRepository;
import com.northstar.northstar_api.repository.ApplicationHistoryRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationHistoryRepository applicationHistoryRepository;

    public ApplicationService(ApplicationRepository applicationRepository, ApplicationHistoryRepository applicationHistoryRepository) {
        this.applicationRepository = applicationRepository;
        this.applicationHistoryRepository = applicationHistoryRepository;
    }

    public List<Application> getAllApplications(
            String status,
            Long caseworkerId,
            String search
    ) {
        return applicationRepository.findAll(status, caseworkerId, search);
    }


    public Application getApplicationByReference(String reference) {
        return applicationRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Application not found: " + reference
                ));
    }

    public Optional<List<ApplicationHistory>> getHistoryByReference(
            String reference
    ) {
        return applicationRepository.findByReference(reference)
                .map(application ->
                        applicationHistoryRepository.findByApplicationReference(reference)
                );
    }

    @Transactional
    public void updateStatus(String reference, UpdateStatusRequest request) {

        if (request.newStatus() == null || request.newStatus().isBlank()
                || request.changedBy() == null || request.changedBy().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A new status and changedBy value are required"
            );
        }

        String currentStatus;

        try {
            currentStatus = applicationRepository.findStatusForUpdate(reference);
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Application not found: " + reference
            );
        }

        String newStatus = request.newStatus()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!StatusTransitionRules.isAllowed(currentStatus, newStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status transition: "
                            + currentStatus + " -> " + newStatus
            );
        }

        applicationRepository.updateStatus(reference, newStatus);

        applicationHistoryRepository.insertStatusChange(
                reference,
                currentStatus,
                newStatus,
                request.changedBy(),
                request.notes()
        );
    }

    @Transactional
    public void updateAssignment(
            String reference,
            UpdateAssignmentRequest request
    ) {
        // Validate the request
        if (request.caseworkerId() == null
                || request.changedBy() == null
                || request.changedBy().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A caseworkerId and changedBy value are required"
            );
        }

        // Retrieve and lock the application
        ApplicationAssignment application;

        try {
            application = applicationRepository.findAssignmentForUpdate(reference);
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Application not found: " + reference
            );
        }

        // Check that the caseworker exists and is active
        if (!applicationRepository.isActiveCaseworker(request.caseworkerId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Caseworker does not exist or is inactive"
            );
        }

        Long previousCaseworkerId = application.caseworkerId();
        Long newCaseworkerId = request.caseworkerId();

        // Reject assigning the same caseworker again
        if (newCaseworkerId.equals(previousCaseworkerId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This caseworker is already assigned to the application"
            );
        }

        String previousStatus = application.status();
        String newStatus = previousStatus;
        String eventType;

        // First assignment
        if (previousCaseworkerId == null) {
            eventType = "ASSIGNED";

            if ("SUBMITTED".equals(previousStatus)) {
                newStatus = "ASSIGNED";
            }
        } else {
            // Reassignment
            eventType = "REASSIGNED";
        }

        // Update the application
        applicationRepository.updateAssignment(
                reference,
                newCaseworkerId,
                newStatus
        );

        // Only record status values when the status actually changes
        String historyPreviousStatus = previousStatus.equals(newStatus)
                ? null
                : previousStatus;

        String historyNewStatus = previousStatus.equals(newStatus)
                ? null
                : newStatus;

        // Record the assignment history
        applicationHistoryRepository.insertAssignmentChange(
                reference,
                eventType,
                historyPreviousStatus,
                historyNewStatus,
                previousCaseworkerId,
                newCaseworkerId,
                request.changedBy(),
                request.notes()
        );
    }

    @Transactional
    public String createApplication(CreateApplicationRequest request) {

        if (!applicationRepository.applicantExists(request.applicantId())) {
            throw new IllegalArgumentException("Applicant not found");
        }

        if (!applicationRepository.propertyExists(request.propertyId())) {
            throw new IllegalArgumentException("Property not found");
        }

        if (!applicationRepository.applicationTypeExists(request.applicationTypeId())) {
            throw new IllegalArgumentException("Application type not found");
        }

        String reference = generateApplicationReference();

        Long applicationId = applicationRepository.createApplication(
                reference,
                request.applicantId(),
                request.propertyId(),
                request.applicationTypeId()
        );

        applicationHistoryRepository.insertCreatedEvent(
                applicationId,
                request.changedBy(),
                request.notes()
        );

        return reference;
    }

    private String generateApplicationReference() {
        int nextNumber = applicationRepository.findNextReferenceNumber();

        return "NS-" + nextNumber;
    }

}
