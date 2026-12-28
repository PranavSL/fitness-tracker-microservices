package com.fitness.activityservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.MongoDatabaseFactory;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.config.additional-location=file:../configserver/src/main/resources/config/activity-service.yml",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
class ActivityserviceApplicationTests {

    @Autowired
    private MongoDatabaseFactory mongo;

    @Test
    void usesTheConfiguredDatabase() {
        assertThat(mongo.getMongoDatabase().getName()).isEqualTo("aiactivityfitness");
    }
}
