package com.ainexus.nexusgateway.provider.anthropic;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AnthropicClient {

    private final RestClient restClient;
    private final String model;

    public AnthropicClient(
            @Value("${nexus.anthropic.base-url}") String baseUrl,
            @Value("${nexus.anthropic.api-key}") String apiKey,
            @Value("${nexus.anthropic.model}") String model) {

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(60));

        this.model = model;
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .defaultHeader("x-api-key", apiKey)
                .defaultHeader("anthropic-version", "2023-06-01")
                .build();
    }

    public AnthropicResponse send(String prompt, int maxTokens) {
        AnthropicRequest request = new AnthropicRequest(
                model, maxTokens, List.of(new Message("user", prompt)));

        return restClient.post()
                .uri("/v1/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(AnthropicResponse.class);
    }
}