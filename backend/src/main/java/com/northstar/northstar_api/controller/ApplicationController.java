
package com.northstar.northstar_api.controller;

import com.northstar.northstar_api.model.Application;
import com.northstar.northstar_api.model.ApplicationHistory;
import com.northstar.northstar_api.model.UpdateAssignmentRequest;
import com.northstar.northstar_api.model.UpdateStatusRequest;
import com.northstar.northstar_api.service.ApplicationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
        return ResponseEntity.of(
                applicationService.getApplicationByReference(reference)
        );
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

}
