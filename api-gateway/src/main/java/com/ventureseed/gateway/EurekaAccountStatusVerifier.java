package com.ventureseed.gateway;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
class EurekaAccountStatusVerifier implements AccountStatusVerifier {
    private final WebClient.Builder webClientBuilder;

    EurekaAccountStatusVerifier(@LoadBalanced WebClient.Builder webClientBuilder) {
        this.webClientBuilder = webClientBuilder;
    }

    @Override
    public Mono<Boolean> isActive(String userId, String bearerToken) {
        return webClientBuilder.build()
                .get()
                .uri("http://AUTH-SERVICE/internal/auth/users/{userId}/active", userId)
                .headers(headers -> headers.setBearerAuth(bearerToken.substring("Bearer ".length())))
                .retrieve()
                .bodyToMono(Boolean.class);
    }
}
