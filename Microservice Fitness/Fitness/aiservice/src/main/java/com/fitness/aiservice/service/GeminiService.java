package com.fitness.aiservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.Map;

@Service

public class GeminiService {
    private final WebClient webClient;
    private final String geminiApiUrl;
    private final String geminiApiKey;
    private final Duration timeout;

    public GeminiService(WebClient.Builder webClientBuilder,
                         @Value("${gemini.api.url}") String geminiApiUrl,
                         @Value("${gemini.api.key}") String geminiApiKey,
                         @Value("${gemini.api.timeout:30s}") Duration timeout)
    {
        this.webClient = webClientBuilder.build();
        this.geminiApiUrl = geminiApiUrl;
        this.geminiApiKey = geminiApiKey;
        this.timeout = timeout;
    }

    public String getRecommendations(String details)
    {
        Map<String,Object> requestBody = Map.of(
                "contents", new Object[]{
                    Map.of(
                            "parts", new Object[]{
                                    Map.of("text",details)
                            }
                    )
                }
        );
        String response= webClient.post()
                .uri(geminiApiUrl)
                .header("Content-Type","application/json")
                .header("x-goog-api-key",geminiApiKey)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(timeout)
                .block();
        return response;
    }


}
