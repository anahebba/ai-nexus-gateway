package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.dto.ExecuteResult;
import com.ainexus.nexusgateway.service.ExecutionService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

/**
 * The front door of AI Nexus: apps call POST /v1/use-cases/{name}/execute.
 * It only receives the request and passes it on. The work happens in ExecutionService.
 */
@RestController
@RequestMapping("/v1/use-cases")
public class ExecuteController {

    // The JSON body, for example {"inputs": {"country": "India"}}
    public record ExecuteRequest(Map<String, String> inputs) {}

    private final ExecutionService service;

    public ExecuteController(ExecutionService service) {
        this.service = service;
    }

    // {useCaseKey} is the use case name in the URL, for example insights.country_pay
    @PostMapping("/{useCaseKey}/execute")
    public ExecuteResult execute(
            // required = false: a missing key reaches our own check, so the caller gets a clear 401
            @RequestHeader(value = "X-API-Key", required = false) String apiKey,
            @PathVariable String useCaseKey,
            @RequestBody ExecuteRequest request) {
        Map<String, String> inputs = request.inputs() == null ? Map.of() : request.inputs();
        return service.execute(apiKey, useCaseKey, inputs);
    }
}
