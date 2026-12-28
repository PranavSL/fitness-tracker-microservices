package com.fitness.userservice;

import com.fitness.userservice.dto.RegisterRequest;
import com.fitness.userservice.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/** Starts the service with its real config on a Postgres that still has the old password column. */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = {
        "spring.config.additional-location=file:../configserver/src/main/resources/config/user-service.yml",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
class UserserviceApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16").withInitScript("legacy-schema.sql");

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void migrationDropsPasswordsAndKeepsUsers() {
        Integer passwordColumns = jdbc.queryForObject(
                "select count(*) from information_schema.columns where table_name = 'users' and column_name = 'password'",
                Integer.class);

        assertThat(passwordColumns).isZero();
        assertThat(userService.getProfileByKeycloakId("kc-old").getEmail()).isEqualTo("old@example.com");
    }

    @Test
    void registersOnceAndReturnsExistingProfileAfterwards() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("new@example.com");
        request.setKeycloakId("kc-new");

        String firstId = userService.register(request).getId();

        assertThat(userService.register(request).getId()).isEqualTo(firstId);
        assertThat(userService.existByUserId("kc-new")).isTrue();
    }
}
