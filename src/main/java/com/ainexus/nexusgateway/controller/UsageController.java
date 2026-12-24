package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.dto.UsageReport;
import com.ainexus.nexusgateway.service.UsageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UsageController {

    private final UsageService service;

    public UsageController(UsageService service) {
        this.service = service;
    }

    @GetMapping("/v1/usage")
    public UsageReport usage(@RequestHeader(value = "X-API-Key", required = false) String apiKey) {
        return service.report(apiKey);
    }
}
