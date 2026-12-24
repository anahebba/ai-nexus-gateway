package com.ainexus.nexusgateway.api;

import com.ainexus.nexusgateway.provider.anthropic.AnthropicClient;
import com.ainexus.nexusgateway.provider.anthropic.AnthropicResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DevClaudeController {

    private final AnthropicClient client;

    public DevClaudeController(AnthropicClient client) {
        this.client = client;
    }

    @GetMapping("/dev/claude")
    public AnthropicResponse ask(
            @RequestParam String prompt,
            @RequestParam(defaultValue = "200") int maxTokens) {
        return client.send(prompt, maxTokens);
    }
}