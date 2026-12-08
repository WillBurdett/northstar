package com.northstar.northstar_api.service;

import com.northstar.northstar_api.exception.ResourceNotFoundException;
import com.northstar.northstar_api.model.Application;
import com.northstar.northstar_api.repository.ApplicationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ApplicantService {

    private final ApplicationRepository applicationRepository;

    public ApplicantService(ApplicationRepository applicationRepository) {
        this.applicationRepository = applicationRepository;
    }

    public List<Application> getApplicationsForApplicant(Long applicantId) {

        if (!applicationRepository.applicantExists(applicantId)) {
            throw new ResourceNotFoundException(
                    "Applicant not found: " + applicantId
            );
        }

        return applicationRepository.findByApplicantId(applicantId);
    }
}