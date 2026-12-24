package com.ainexus.nexusgateway.provider.anthropic;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Sends web requests to Claude. It knows the address, the key and the timeouts, and nothing else. */
@Component
public class AnthropicClient {

    private final RestClient restClient;

    public AnthropicClient(
            @Value("${nexus.anthropic.base-url}") String baseUrl,
            @Value("${nexus.anthropic.api-key}") String apiKey) {

        // Wait at most 5 seconds for a connection
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        // Wait at most 60 seconds for the answer. Without a limit, a stuck call holds a thread forever
        factory.setReadTimeout(Duration.ofSeconds(60));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .defaultHeader("x-api-key", apiKey)
                .defaultHeader("anthropic-version", "2023-06-01")
                .build();
    }

    public AnthropicResponse send(AnthropicRequest request) {
        return restClient.post()
                .uri("/v1/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(AnthropicResponse.class);
    }
}
