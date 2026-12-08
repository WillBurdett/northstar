
package com.northstar.northstar_api.controller;

import com.northstar.northstar_api.model.*;
import com.northstar.northstar_api.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public List<Application> getAllApplications(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long caseworkerId,
            @RequestParam(required = false) String search
    ) {
        return applicationService.getAllApplications(
                status,
                caseworkerId,
                search
        );
    }

    @GetMapping("/{reference}")
    public ResponseEntity<Application> getApplicationByReference(
            @PathVariable String reference
    ) {
        Application application = applicationService.getApplicationByReference(reference);
        return ResponseEntity.ok(application);
    }

    @GetMapping("/{reference}/history")
    public ResponseEntity<List<ApplicationHistory>> getApplicationHistory(
            @PathVariable String reference
    ) {
        return ResponseEntity.of(
                applicationService.getHistoryByReference(reference)
        );
    }

    @PatchMapping("/{reference}/status")
    public ResponseEntity<Void> updateApplicationStatus(
            @PathVariable String reference,
            @RequestBody UpdateStatusRequest request
    ) {
        applicationService.updateStatus(reference, request);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{reference}/assignment")
    public ResponseEntity<Void> updateApplicationAssignment(
            @PathVariable String reference,
            @RequestBody UpdateAssignmentRequest request
    ) {
        applicationService.updateAssignment(reference, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    public ResponseEntity<Void> createApplication(
            @Valid @RequestBody CreateApplicationRequest request
    ) {
        String reference = applicationService.createApplication(request);

        return ResponseEntity
                .created(
                        ServletUriComponentsBuilder
                                .fromCurrentContextPath()
                                .path("/api/applications/{reference}")
                                .buildAndExpand(reference)
                                .toUri()
                )
                .build();
    }

}
