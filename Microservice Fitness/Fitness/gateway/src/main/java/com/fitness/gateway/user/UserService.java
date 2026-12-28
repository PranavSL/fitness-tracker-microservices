package com.fitness.gateway.user;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final WebClient userServiceWebClient;

    public Mono<Boolean> validateUser(String userId) {
        return userServiceWebClient.get()
                .uri("/api/users/{userId}/validate", userId)
                .retrieve()
                .bodyToMono(Boolean.class)
                .onErrorMap(WebClientException.class, this::unavailable);
    }

    public Mono<UserResponse> registerUser(RegisterRequest request) {
        log.info("Registering user {}", request.getKeycloakId());
        return userServiceWebClient.post()
                .uri("/api/users/register")
                .bodyValue(request)
                .retrieve()
                .bodyToMono(UserResponse.class)
                .onErrorMap(WebClientException.class, this::unavailable);
    }

    private ResponseStatusException unavailable(Throwable cause) {
        log.error("Call to user-service failed", cause);
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "User service is unavailable", cause);
    }
}
