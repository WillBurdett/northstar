package com.northstar.northstar_api.service;

import com.northstar.northstar_api.exception.ResourceNotFoundException;
import com.northstar.northstar_api.model.Application;
import com.northstar.northstar_api.model.Caseworker;
import com.northstar.northstar_api.repository.ApplicationRepository;
import com.northstar.northstar_api.repository.CaseworkerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CaseworkerService {

    private final ApplicationRepository applicationRepository;
    private final CaseworkerRepository caseworkerRepository;

    public CaseworkerService(ApplicationRepository applicationRepository, CaseworkerRepository caseworkerRepository) {
        this.applicationRepository = applicationRepository;
        this.caseworkerRepository = caseworkerRepository;
    }

    public List<Caseworker> getAllCaseworkers() {
        return caseworkerRepository.findAll();
    }

    public List<Application> getApplicationsForCaseworker(Long caseworkerId) {

        if (!caseworkerRepository.existsById(caseworkerId)) {
            throw new ResourceNotFoundException(
                    "Caseworker not found: " + caseworkerId
            );
        }

        return applicationRepository.findByCaseworkerId(caseworkerId);
    }
}