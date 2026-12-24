package com.ainexus.nexusgateway.api;

import com.ainexus.nexusgateway.provider.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DevAiController {

    private final ProviderRegistry registry;

    public DevAiController(ProviderRegistry registry) {
        this.registry = registry;
    }

    @GetMapping("/dev/ask")
    public AiResponse ask(
            @RequestParam String prompt,
            @RequestParam(defaultValue = "ANTHROPIC") String provider,
            @RequestParam(defaultValue = "claude-haiku-5-5") String model,
            @RequestParam(defaultValue = "200") int maxTokens) {
        return registry.get(provider).call(new AiRequest(model, prompt, maxTokens));
    }
}