package com.fitness.nutritionservice.gemini;

import com.fasterxml.jackson.databind.JsonNode;
import com.fitness.nutritionservice.exception.AiResponseException;
import com.fitness.nutritionservice.exception.AiUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Sends one prompt to Gemini and returns the text of the answer. */
@Component
@Slf4j
public class GeminiClient {

    private final WebClient webClient;
    private final String url;
    private final String key;
    private final Duration timeout;

    public GeminiClient(WebClient.Builder builder,
                        @Value("${gemini.api.url}") String url,
                        @Value("${gemini.api.key}") String key,
                        @Value("${gemini.api.timeout:30s}") Duration timeout) {
        this.webClient = builder.build();
        this.url = url;
        this.key = key;
        this.timeout = timeout;
    }

    /**
     * @param parts  text and inline image parts of the prompt
     * @param schema JSON schema the answer has to follow
     */
    public String generateJson(List<Map<String, Object>> parts, Map<String, Object> schema) {
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", parts)),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "responseSchema", schema));
        JsonNode answer;
        try {
            answer = webClient.post()
                    .uri(url)
                    .header("x-goog-api-key", key)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    // Someone is waiting, so only one quick retry when Gemini is overloaded.
                    .retryWhen(Retry.fixedDelay(1, Duration.ofSeconds(1)).filter(GeminiClient::isTemporary))
                    .timeout(timeout)
                    .block();
        } catch (RuntimeException e) {
            log.warn("Gemini call failed: {}", e.toString());
            throw new AiUnavailableException("The AI service is unavailable right now", e);
        }
        String text = answer == null ? "" : answer.path("candidates").path(0)
                .path("content").path("parts").path(0).path("text").asText();
        if (text.isBlank()) {
            throw new AiResponseException("The AI gave no answer", null);
        }
        return text;
    }

    private static boolean isTemporary(Throwable error) {
        return error instanceof WebClientResponseException e
                && (e.getStatusCode().is5xxServerError() || e.getStatusCode().value() == 429);
    }
}
