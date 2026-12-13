package com.blossom.ecomm.identity.domain.model;

import java.time.Instant;
import java.util.UUID;

/** One refresh token. Sessions created by rotation share the same {@code familyId}. */
public record RefreshSession(
    UUID id,
    UUID userId,
    UUID familyId,
    String tokenHash,
    Instant expiresAt,
    Instant revokedAt,
    UUID replacedBySessionId,
    Instant createdAt) {

  public boolean isRevoked() {
    return revokedAt != null;
  }

  public boolean isExpired(Instant now) {
    return !expiresAt.isAfter(now);
  }
}
