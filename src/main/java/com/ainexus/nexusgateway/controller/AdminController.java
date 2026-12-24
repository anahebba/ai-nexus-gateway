package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.service.AdminService;
import java.util.Map;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/admin/use-cases")
public class AdminController {

    public record ActivateRequest(String application, int version) {}

    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @PostMapping("/{useCaseKey}/activate")
    public Map<String, Object> activate(
            @RequestHeader(value = "X-Admin-Key", required = false) String adminKey,
            @PathVariable String useCaseKey,
            @RequestBody ActivateRequest request) {
        service.activate(adminKey, request.application(), useCaseKey, request.version());
        return Map.of("useCase", useCaseKey, "activeVersion", request.version());
    }
}