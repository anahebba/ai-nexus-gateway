package com.ainexus.nexusgateway.provider.ollama;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Sends web requests to Ollama, which runs AI models on your own computer. No key is needed. */
@Component
public class OllamaClient {

    private final RestClient restClient;

    public OllamaClient(@Value("${nexus.ollama.base-url}") String baseUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                // the simpler version of HTTP is enough for a local server
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        // A laptop is slower than Claude's servers, so wait up to 120 seconds
        factory.setReadTimeout(Duration.ofSeconds(120));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .build();
    }

    public OllamaResponse send(OllamaRequest request) {
        return restClient.post()
                .uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(OllamaResponse.class);
    }
}
