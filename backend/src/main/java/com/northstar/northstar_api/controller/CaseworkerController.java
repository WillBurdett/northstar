package com.northstar.northstar_api.controller;

import com.northstar.northstar_api.model.Application;
import com.northstar.northstar_api.model.Caseworker;
import com.northstar.northstar_api.service.CaseworkerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/caseworkers")
public class CaseworkerController {

    private final CaseworkerService caseworkerService;

    public CaseworkerController(CaseworkerService caseworkerService) {
        this.caseworkerService = caseworkerService;
    }

    @GetMapping
    public List<Caseworker> getAllCaseworkers() {
        return caseworkerService.getAllCaseworkers();
    }

    @GetMapping("/{id}/applications")
    public List<Application> getApplicationsForCaseworker(
            @PathVariable Long id
    ) {
        return caseworkerService.getApplicationsForCaseworker(id);
    }
}