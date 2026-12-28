package com.fitness.aiservice;

import com.fitness.aiservice.model.Recommendation;
import com.fitness.aiservice.repository.RecommendationRepository;
import com.fitness.aiservice.service.GeminiService;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Runs the real listener, config and error handling against an in-memory Kafka broker. */
@SpringBootTest(properties = {
        "spring.config.additional-location=file:../configserver/src/main/resources/config/ai-service.yml",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "GEMINI_URL=http://gemini.test",
        "GEMINI_KEY=test",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.kafka.consumer.auto-offset-reset=earliest",
        "kafka.retry.initial-interval=50"
})
@EmbeddedKafka(partitions = 1, topics = {"activity-events", "activity-events.DLT"})
class AiserviceApplicationTests {

    private static final String GOOD_ANSWER = """
            {"candidates":[{"content":{"parts":[{"text":"```json\\n{\\"analysis\\":{\\"overall\\":\\"Nice run\\"}}\\n```"}]}}]}""";

    @Autowired
    private EmbeddedKafkaBroker broker;

    @MockitoBean
    private GeminiService gemini;

    @MockitoBean
    private RecommendationRepository repository;

    /** Each test uses its own duration, which ends up in the prompt and tells the mock calls apart. */
    private void send(String id, int duration) {
        sendRaw("{\"id\":\"" + id + "\",\"userId\":\"alice\",\"type\":\"RUNNING\",\"duration\":" + duration
                + ",\"caloriesBurned\":300,\"startTime\":\"2026-01-05T10:00:00\"}");
    }

    private void sendRaw(String message) {
        var factory = new DefaultKafkaProducerFactory<>(
                KafkaTestUtils.producerProps(broker), new StringSerializer(), new StringSerializer());
        try {
            new KafkaTemplate<>(factory).send("activity-events", message).join();
        } finally {
            factory.destroy();
        }
    }

    private Recommendation savedRecommendation() {
        ArgumentCaptor<Recommendation> saved = ArgumentCaptor.forClass(Recommendation.class);
        verify(repository, timeout(15000)).save(saved.capture());
        return saved.getValue();
    }

    private void assertDeadLettered(String expected) {
        var props = KafkaTestUtils.consumerProps(UUID.randomUUID().toString(), "false", broker);
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(
                props, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, false, "activity-events.DLT");
            long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
            while (System.nanoTime() < deadline) {
                for (ConsumerRecord<String, String> message : consumer.poll(Duration.ofMillis(200))) {
                    if (message.value().contains(expected)) {
                        return;
                    }
                }
            }
        }
        throw new AssertionError("Not dead-lettered: " + expected);
    }

    @Test
    void savesAiRecommendation() {
        when(gemini.getRecommendations(any())).thenReturn(GOOD_ANSWER);

        send("ok", 11);

        Recommendation saved = savedRecommendation();
        assertThat(saved.getId()).isEqualTo("ok");
        assertThat(saved.getUserId()).isEqualTo("alice");
        assertThat(saved.getRecommendation()).contains("Nice run");
    }

    @Test
    void retriesUnusableAnswers() {
        when(gemini.getRecommendations(any()))
                .thenReturn("{}")
                .thenThrow(new IllegalStateException("timeout"))
                .thenReturn(GOOD_ANSWER);

        send("flaky", 12);

        assertThat(savedRecommendation().getRecommendation()).contains("Nice run");
        verify(gemini, times(3)).getRecommendations(contains("12 minutes"));
    }

    @Test
    void savesFallbackAndDeadLettersWhenRetriesRunOut() {
        when(gemini.getRecommendations(any())).thenThrow(new IllegalStateException("down"));

        send("broken", 13);

        Recommendation saved = savedRecommendation();
        assertThat(saved.getId()).isEqualTo("broken");
        assertThat(saved.getRecommendation()).contains("Unable to generate");
        verify(gemini, times(3)).getRecommendations(contains("13 minutes"));
        assertDeadLettered("\"id\":\"broken\"");
    }

    @Test
    void doesNotRetryRejectedRequests() {
        when(gemini.getRecommendations(any())).thenThrow(
                WebClientResponseException.create(HttpStatus.UNAUTHORIZED.value(), "Unauthorized", null, null, null));

        send("badkey", 14);

        assertThat(savedRecommendation().getId()).isEqualTo("badkey");
        assertDeadLettered("\"id\":\"badkey\"");
        verify(gemini, times(1)).getRecommendations(contains("14 minutes"));
    }

    @Test
    void unreadableMessageDoesNotBlockTheNextOne() {
        when(gemini.getRecommendations(any())).thenReturn(GOOD_ANSWER);

        sendRaw("this is not json");
        send("after-poison", 15);

        assertThat(savedRecommendation().getId()).isEqualTo("after-poison");
        assertDeadLettered("this is not json");
    }
}
