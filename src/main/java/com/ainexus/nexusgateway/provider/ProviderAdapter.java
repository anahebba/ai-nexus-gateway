package com.ainexus.nexusgateway.provider;

public interface ProviderAdapter {
    String name();
    AiResponse call(AiRequest request);
}