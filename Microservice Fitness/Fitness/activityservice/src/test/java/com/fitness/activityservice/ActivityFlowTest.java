package com.fitness.activityservice;

import com.fitness.activityservice.services.UserValidationService;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** One request through controller, MongoDB and Kafka, with only the user service mocked. */
@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.config.additional-location=file:../configserver/src/main/resources/config/activity-service.yml",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
class ActivityFlowTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.1.1");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UserValidationService userValidationService;

    @Test
    void storesActivityForItsOwnerAndPublishesIt() throws Exception {
        when(userValidationService.validateUser("alice")).thenReturn(true);

        mvc.perform(post("/api/activities").header("X-User-ID", "alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"RUNNING","duration":42,"caloriesBurned":400,
                                 "startTime":"2026-01-05T10:00","additionalMetrics":{"distanceKm":7.5}}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty());

        mvc.perform(get("/api/activities").header("X-User-ID", "alice"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].additionalMetrics.distanceKm").value(7.5))
                .andExpect(jsonPath("$[0].createdAt").isNotEmpty());
        mvc.perform(get("/api/activities").header("X-User-ID", "bob"))
                .andExpect(jsonPath("$.length()").value(0));

        ConsumerRecord<String, String> event = nextEvent();
        assertThat(event.key()).isEqualTo("alice");
        assertThat(event.value()).contains("\"type\":\"RUNNING\"", "\"duration\":42");
    }

    private ConsumerRecord<String, String> nextEvent() {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "test",
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(
                config, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            consumer.subscribe(List.of("activity-events"));
            long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
            while (System.nanoTime() < deadline) {
                for (ConsumerRecord<String, String> event : consumer.poll(Duration.ofMillis(200))) {
                    return event;
                }
            }
        }
        throw new AssertionError("No event published");
    }
}
