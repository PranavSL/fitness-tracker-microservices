package com.fitness.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Runs the gateway with its real route config; one stub server plays all downstream services. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.config.additional-location=file:../configserver/src/main/resources/config/gateway-service.yml",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
class GatewayApplicationTests {

    private static final List<String> requests = new CopyOnWriteArrayList<>();
    private static final List<String> registrations = new CopyOnWriteArrayList<>();
    private static volatile boolean userExists;
    private static volatile int userServiceStatus;
    private static final HttpServer downstream = startDownstream();

    @MockitoBean
    private ReactiveJwtDecoder jwtDecoder;

    @Autowired
    private WebTestClient client;

    @DynamicPropertySource
    static void services(DynamicPropertyRegistry registry) {
        for (String service : List.of("USER-SERVICE", "ACTIVITY-SERVICE", "AI-SERVICE")) {
            registry.add("spring.cloud.discovery.client.simple.instances.[" + service + "][0].uri",
                    () -> "http://localhost:" + downstream.getAddress().getPort());
        }
    }

    private static HttpServer startDownstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                String body;
                int status = 200;
                if (path.endsWith("/validate")) {
                    status = userServiceStatus;
                    body = String.valueOf(userExists);
                } else if (path.endsWith("/register")) {
                    registrations.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                    body = "{}";
                } else {
                    List<String> ids = exchange.getRequestHeaders().get("X-User-ID");
                    requests.add(path + " " + ids);
                    body = "[]";
                }
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @AfterAll
    static void stopDownstream() {
        downstream.stop(0);
    }

    @BeforeEach
    void setUp() {
        requests.clear();
        registrations.clear();
        userExists = true;
        userServiceStatus = 200;
        when(jwtDecoder.decode("alice-token")).thenReturn(Mono.just(Jwt.withTokenValue("alice-token")
                .header("alg", "RS256")
                .subject("alice")
                .claim("email", "alice@example.com")
                .claim("given_name", "Alice")
                .claim("family_name", "Example")
                .build()));
    }

    private WebTestClient.ResponseSpec getAsAlice(String path) {
        return client.get().uri(path)
                .header("Authorization", "Bearer alice-token")
                .header("X-User-ID", "bob")
                .exchange();
    }

    @Test
    void replacesSpoofedUserIdWithTokenSubject() {
        getAsAlice("/api/activities").expectStatus().isOk();

        assertThat(requests).containsExactly("/api/activities [alice]");
        assertThat(registrations).isEmpty();
    }

    @Test
    void registersUnknownUserFromTokenBeforeForwarding() {
        userExists = false;

        getAsAlice("/api/activities").expectStatus().isOk();

        assertThat(registrations).singleElement().asString()
                .contains("\"keycloakId\":\"alice\"", "alice@example.com")
                .doesNotContain("password", "bob");
        assertThat(requests).containsExactly("/api/activities [alice]");
    }

    @Test
    void rejectsRequestsWithoutToken() {
        client.get().uri("/api/activities").header("X-User-ID", "bob")
                .exchange().expectStatus().isUnauthorized();

        assertThat(requests).isEmpty();
    }

    @Test
    void exposesOnlyTheCallersOwnProfile() {
        getAsAlice("/api/users/me").expectStatus().isOk();
        getAsAlice("/api/users/some-other-id").expectStatus().isNotFound();
        getAsAlice("/api/users/register").expectStatus().isNotFound();

        assertThat(requests).containsExactly("/api/users/me [alice]");
    }

    @Test
    void returns503WhenUserServiceFails() {
        userServiceStatus = 500;

        getAsAlice("/api/activities").expectStatus().isEqualTo(503);

        assertThat(requests).isEmpty();
    }
}
