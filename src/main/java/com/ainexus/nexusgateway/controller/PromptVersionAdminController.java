package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.service.PromptVersionAdminService;
import java.util.Map;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lets an admin choose which prompt version is live.
 * It needs the admin key. An app's own key is refused.
 */
@RestController
@RequestMapping("/v1/admin/use-cases")
public class PromptVersionAdminController {

    // The JSON body, for example {"application": "salary-app", "version": 3}
    public record ActivatePromptVersionRequest(String application, int version) {}

    private final PromptVersionAdminService service;

    public PromptVersionAdminController(PromptVersionAdminService service) {
        this.service = service;
    }

    // Example: POST /v1/admin/use-cases/insights.narrative/activate
    @PostMapping("/{useCaseKey}/activate")
    public Map<String, Object> activatePromptVersion(
            @RequestHeader(value = "X-Admin-Key", required = false) String adminKey,
            @PathVariable String useCaseKey,
            @RequestBody ActivatePromptVersionRequest request) {
        service.activatePromptVersion(adminKey, request.application(), useCaseKey, request.version());
        return Map.of("useCase", useCaseKey, "activeVersion", request.version());
    }
}
