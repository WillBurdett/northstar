package com.northstar.northstar_api.controller;

import com.northstar.northstar_api.model.Applicant;
import com.northstar.northstar_api.model.Application;
import com.northstar.northstar_api.service.ApplicantService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applicants")
public class ApplicantController {

    private final ApplicantService applicantService;

    public ApplicantController(ApplicantService applicantService) {
        this.applicantService = applicantService;
    }

    @GetMapping
    public List<Applicant> getAllApplicants() {
        return applicantService.getAllApplicants();
    }

    @GetMapping("/{id}/applications")
    public List<Application> getApplicationsForApplicant(
            @PathVariable Long id
    ) {
        return applicantService.getApplicationsForApplicant(id);
    }
}