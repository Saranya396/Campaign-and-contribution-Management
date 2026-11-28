package com.ventureseed.gateway;

import reactor.core.publisher.Mono;

interface AccountStatusVerifier {
    Mono<Boolean> isActive(String userId, String bearerToken);
}
