package com.blossom.ecomm.identity.application.port.out;

import com.blossom.ecomm.identity.domain.model.RefreshSession;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshSessionRepositoryPort {
  void insert(RefreshSession session);

  Optional<RefreshSession> findByTokenHash(String tokenHash);

  /** Atomically revokes a still-active session. Returns false if it was already revoked. */
  boolean revokeIfActive(UUID sessionId, UUID replacedBySessionId, Instant now);

  void revokeFamily(UUID familyId, Instant now);
}
