package com.blossom.ecomm.identity.infrastructure.persistence;

import com.blossom.ecomm.identity.application.port.out.RefreshSessionRepositoryPort;
import com.blossom.ecomm.identity.domain.model.RefreshSession;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class RefreshSessionPersistenceAdapter implements RefreshSessionRepositoryPort {

  private final RefreshSessionJpaRepository repository;

  public RefreshSessionPersistenceAdapter(RefreshSessionJpaRepository repository) {
    this.repository = repository;
  }

  /** Expired tokens are unusable, so reuse detection does not need them. */
  @Scheduled(cron = "${app.purge.cron}")
  @Transactional
  public void purgeExpired() {
    repository.deleteExpired(Instant.now());
  }

  @Override
  public void insert(RefreshSession session) {
    repository.saveAndFlush(RefreshSessionJpaEntity.from(session));
  }

  @Override
  public Optional<RefreshSession> findByTokenHash(String tokenHash) {
    return repository.findByTokenHash(tokenHash).map(RefreshSessionJpaEntity::toDomain);
  }

  @Override
  public boolean revokeIfActive(UUID sessionId, UUID replacedBySessionId, Instant now) {
    return repository.revokeIfActive(sessionId, replacedBySessionId, now) == 1;
  }

  @Override
  public void revokeFamily(UUID familyId, Instant now) {
    repository.revokeFamily(familyId, now);
  }
}
