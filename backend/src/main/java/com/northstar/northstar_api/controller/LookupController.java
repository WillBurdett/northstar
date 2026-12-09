package com.northstar.northstar_api.controller;

import com.northstar.northstar_api.model.ApplicationType;
import com.northstar.northstar_api.model.Property;
import com.northstar.northstar_api.service.LookupService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class LookupController {

    private final LookupService lookupService;

    public LookupController(LookupService lookupService) {
        this.lookupService = lookupService;
    }

    @GetMapping("/properties")
    public List<Property> getAllProperties() {
        return lookupService.getAllProperties();
    }

    @GetMapping("/application-types")
    public List<ApplicationType> getAllApplicationTypes() {
        return lookupService.getAllApplicationTypes();
    }
}