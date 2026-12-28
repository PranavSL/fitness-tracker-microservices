package com.fitness.aiservice.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeminiServiceTest {

    @Test
    void givesUpWhenGeminiDoesNotAnswer() {
        WebClient.Builder silent = WebClient.builder().exchangeFunction(request -> Mono.never());
        GeminiService service = new GeminiService(silent, "http://gemini.test", "key", Duration.ofMillis(50));

        assertThatThrownBy(() -> service.getRecommendations("prompt")).hasCauseInstanceOf(TimeoutException.class);
    }
}
