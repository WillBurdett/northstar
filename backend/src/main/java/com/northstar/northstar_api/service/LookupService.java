package com.northstar.northstar_api.service;

import com.northstar.northstar_api.model.ApplicationType;
import com.northstar.northstar_api.model.Property;
import com.northstar.northstar_api.repository.LookupRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LookupService {

    private final LookupRepository lookupRepository;

    public LookupService(LookupRepository lookupRepository) {
        this.lookupRepository = lookupRepository;
    }

    public List<Property> getAllProperties() {
        return lookupRepository.findAllProperties();
    }

    public List<ApplicationType> getAllApplicationTypes() {
        return lookupRepository.findAllApplicationTypes();
    }
}