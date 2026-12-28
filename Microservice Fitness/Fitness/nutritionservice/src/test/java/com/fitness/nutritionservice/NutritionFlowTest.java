package com.fitness.nutritionservice;

import com.jayway.jsonpath.JsonPath;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs the service with its real config against real MongoDB and Kafka containers. */
@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.config.additional-location=file:../configserver/src/main/resources/config/nutrition-service.yml",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "GEMINI_URL=http://gemini.test",
        "GEMINI_KEY=test"
})
class NutritionFlowTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.1.1");

    @Autowired
    private MockMvc mvc;

    @Test
    void mealsBelongToOneUserAndOneDay() throws Exception {
        String created = mvc.perform(post("/api/meals").header("X-User-ID", "alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"2026-12-28","type":"LUNCH","foods":[
                                 {"name":"Rice","grams":150,"kcal":195,"protein":4.1,"carbs":42,"fat":0.5},
                                 {"name":"Eggs","grams":120,"kcal":172,"protein":15.1,"carbs":0.8,"fat":11.9}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totals.kcal").value(367))
                .andExpect(jsonPath("$.totals.protein").value(19.2))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.id");

        expectMeals("alice", "2026-12-28", 1);
        expectMeals("alice", "2026-12-27", 0);
        expectMeals("bob", "2026-12-28", 0);

        mvc.perform(delete("/api/meals/" + id).header("X-User-ID", "bob")).andExpect(status().isNotFound());
        expectMeals("alice", "2026-12-28", 1);
        mvc.perform(delete("/api/meals/" + id).header("X-User-ID", "alice")).andExpect(status().isNoContent());
        expectMeals("alice", "2026-12-28", 0);
    }

    @Test
    void workoutCountsOnceEvenWhenTheEventArrivesTwice() throws Exception {
        String run = event("run", "carol", 300);
        send(run, "not json", run, event("other-user", "dave", 999), event("last", "carol", 50));

        long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (JsonPath.<Integer>read(daily("carol"), "$.workouts.length()") < 2 && System.nanoTime() < deadline) {
            Thread.sleep(200);
        }

        assertThat(JsonPath.<Integer>read(daily("carol"), "$.burned")).isEqualTo(350);
        assertThat(JsonPath.<Integer>read(daily("carol"), "$.remainingKcal")).isEqualTo(2350);
    }

    @Test
    void goalsAreValidatedAndSaved() throws Exception {
        mvc.perform(put("/api/nutrition/goals").header("X-User-ID", "erin").contentType(MediaType.APPLICATION_JSON)
                .content("{\"kcal\":800,\"protein\":90}")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.kcal").exists());
        mvc.perform(get("/api/nutrition/goals").header("X-User-ID", "erin"))
                .andExpect(jsonPath("$.isDefault").value(true));

        mvc.perform(put("/api/nutrition/goals").header("X-User-ID", "erin").contentType(MediaType.APPLICATION_JSON)
                .content("{\"kcal\":2400,\"protein\":90}")).andExpect(status().isOk());

        assertThat(JsonPath.<Integer>read(daily("erin"), "$.goals.kcal")).isEqualTo(2400);
        assertThat(JsonPath.<Boolean>read(daily("erin"), "$.goals.isDefault")).isFalse();
    }

    private static String event(String id, String user, int kcal) {
        return """
                {"id":"%s","userId":"%s","type":"RUNNING","duration":30,"caloriesBurned":%d,
                "startTime":"2026-12-28T23:30:00","additionalMetrics":{"distanceKm":5}}""".formatted(id, user, kcal);
    }

    private static void send(String... messages) {
        var factory = new DefaultKafkaProducerFactory<>(
                Map.<String, Object>of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers()),
                new StringSerializer(), new StringSerializer());
        try {
            var template = new KafkaTemplate<>(factory);
            for (String message : messages) {
                template.send("activity-events", "key", message).join();
            }
        } finally {
            factory.destroy();
        }
    }

    private String daily(String user) throws Exception {
        return mvc.perform(get("/api/nutrition/daily").param("date", "2026-12-28").header("X-User-ID", user))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private void expectMeals(String user, String date, int count) throws Exception {
        mvc.perform(get("/api/meals").param("date", date).header("X-User-ID", user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(count));
    }
}
