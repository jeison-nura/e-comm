package com.blossom.ecomm.orders.infrastructure.persistence;

import com.blossom.ecomm.orders.application.dto.IdempotencyRecord;
import com.blossom.ecomm.orders.application.port.out.IdempotencyRepositoryPort;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class IdempotencyPersistenceAdapter implements IdempotencyRepositoryPort {

  private final IdempotencyJpaRepository repository;
  private final Duration retention;

  public IdempotencyPersistenceAdapter(
      IdempotencyJpaRepository repository,
      @Value("${app.orders.idempotency-retention}") Duration retention) {
    this.repository = repository;
    this.retention = retention;
  }

  /** After this, a repeated key counts as a new purchase: keep retention above any retry window. */
  @Scheduled(cron = "${app.purge.cron}")
  @Transactional
  public void purgeExpired() {
    repository.deleteOlderThan(Instant.now().minus(retention));
  }

  @Override
  public boolean claim(UUID userId, UUID key, String requestHash, UUID orderId, Instant now) {
    return repository.claim(UUID.randomUUID(), userId, key, requestHash, orderId, now) == 1;
  }

  @Override
  public Optional<IdempotencyRecord> find(UUID userId, UUID key) {
    return repository
        .findByUserIdAndIdempotencyKey(userId, key)
        .map(e -> new IdempotencyRecord(e.requestHash(), e.orderId()));
  }
}
