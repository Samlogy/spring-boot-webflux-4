package com.example.boilerplate.infrastructure.idempotency;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface IdempotencyKeyRepository extends ReactiveCrudRepository<IdempotencyKey, Long> {

    Mono<Boolean> existsByKey(String key);
}
