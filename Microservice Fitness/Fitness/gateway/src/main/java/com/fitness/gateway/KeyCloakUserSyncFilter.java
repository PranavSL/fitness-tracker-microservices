package com.fitness.gateway;

import com.fitness.gateway.user.RegisterRequest;
import com.fitness.gateway.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/**
 * Creates a user-service profile on a Keycloak user's first request and tells the downstream
 * services who is calling. The id always comes from the verified token: any X-User-ID header
 * sent by the client is overwritten or removed.
 */
@Component
@RequiredArgsConstructor
public class KeyCloakUserSyncFilter implements WebFilter {

    static final String USER_ID_HEADER = "X-User-ID";

    private final UserService userService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        return exchange.getPrincipal()
                .ofType(JwtAuthenticationToken.class)
                .map(JwtAuthenticationToken::getToken)
                .flatMap(jwt -> syncUser(jwt).thenReturn(withUserId(exchange, jwt.getSubject())))
                .defaultIfEmpty(withoutUserId(exchange))
                .flatMap(chain::filter);
    }

    private Mono<Void> syncUser(Jwt jwt) {
        return userService.validateUser(jwt.getSubject())
                .flatMap(exists -> exists
                        ? Mono.empty()
                        : userService.registerUser(toRegisterRequest(jwt)).then());
    }

    private RegisterRequest toRegisterRequest(Jwt jwt) {
        RegisterRequest request = new RegisterRequest();
        request.setKeycloakId(jwt.getSubject());
        request.setEmail(jwt.getClaimAsString("email"));
        request.setFirstName(jwt.getClaimAsString("given_name"));
        request.setLastName(jwt.getClaimAsString("family_name"));
        return request;
    }

    private ServerWebExchange withUserId(ServerWebExchange exchange, String userId) {
        return exchange.mutate()
                .request(request -> request.headers(headers -> headers.set(USER_ID_HEADER, userId)))
                .build();
    }

    private ServerWebExchange withoutUserId(ServerWebExchange exchange) {
        return exchange.mutate()
                .request(request -> request.headers(headers -> headers.remove(USER_ID_HEADER)))
                .build();
    }
}
