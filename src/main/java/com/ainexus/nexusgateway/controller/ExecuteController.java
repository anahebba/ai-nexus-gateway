package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.dto.ExecuteResult;
import com.ainexus.nexusgateway.service.ExecutionService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/use-cases")
public class ExecuteController {

    public record ExecuteRequest(Map<String, String> inputs) {}

    private final ExecutionService service;

    public ExecuteController(ExecutionService service) {
        this.service = service;
    }

    @PostMapping("/{useCaseKey}/execute")
    public ExecuteResult execute(
            @RequestHeader(value = "X-API-Key", required = false) String apiKey,
            @PathVariable String useCaseKey,
            @RequestBody ExecuteRequest request) {
        Map<String, String> inputs = request.inputs() == null ? Map.of() : request.inputs();
        return service.execute(apiKey, useCaseKey, inputs);
    }
}