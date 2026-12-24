package com.ainexus.nexusgateway.provider;

/**
 * What every AI provider must be able to do. Each provider has its own class that follows this.
 * This is the adapter pattern: the rest of Nexus never sees the format of Claude or Ollama.
 */
public interface ProviderAdapter {
    // The name used in the provider column of use_case_config, for example ANTHROPIC
    String name();
    // Asks the AI, and returns the answer in our own format
    AiResponse call(AiRequest request);
}
