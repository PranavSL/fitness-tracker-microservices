package com.fitness.aiservice.repository;

import com.fitness.aiservice.model.Recommendation;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@DataMongoTest(properties = "spring.cloud.config.enabled=false")
class RecommendationRepositoryTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Autowired
    private RecommendationRepository repository;

    private Recommendation recommendation(String text) {
        return Recommendation.builder().id("a1").activityId("a1").userId("alice").recommendation(text).build();
    }

    @Test
    void redeliveredActivityOverwritesAndStaysPrivate() {
        repository.save(recommendation("fallback"));
        repository.save(recommendation("real feedback"));

        assertThat(repository.findByUserId("alice")).singleElement()
                .extracting(Recommendation::getRecommendation).isEqualTo("real feedback");
        assertThat(repository.findByActivityIdAndUserId("a1", "alice")).isPresent();
        assertThat(repository.findByActivityIdAndUserId("a1", "bob")).isEmpty();
    }
}
