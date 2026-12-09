package com.northstar.northstar_api.service;

import com.northstar.northstar_api.exception.ResourceNotFoundException;
import com.northstar.northstar_api.model.Applicant;
import com.northstar.northstar_api.model.Application;
import com.northstar.northstar_api.repository.ApplicationRepository;
import com.northstar.northstar_api.repository.LookupRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ApplicantService {

    private final ApplicationRepository applicationRepository;
    private final LookupRepository lookupRepository;

    public ApplicantService(
            ApplicationRepository applicationRepository,
            LookupRepository lookupRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.lookupRepository = lookupRepository;
    }

    public List<Applicant> getAllApplicants() {
        return lookupRepository.findAllApplicants();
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