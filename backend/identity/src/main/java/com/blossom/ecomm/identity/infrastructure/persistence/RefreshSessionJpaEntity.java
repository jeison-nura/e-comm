package com.blossom.ecomm.identity.infrastructure.persistence;

import com.blossom.ecomm.identity.domain.model.RefreshSession;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "identity", name = "refresh_sessions")
public class RefreshSessionJpaEntity {

  @Id private UUID id;

  @Column(name = "user_id")
  private UUID userId;

  @Column(name = "family_id")
  private UUID familyId;

  @Column(name = "token_hash")
  private String tokenHash;

  @Column(name = "expires_at")
  private Instant expiresAt;

  @Column(name = "revoked_at")
  private Instant revokedAt;

  @Column(name = "replaced_by_session_id")
  private UUID replacedBySessionId;

  @Column(name = "created_at")
  private Instant createdAt;

  protected RefreshSessionJpaEntity() {}

  static RefreshSessionJpaEntity from(RefreshSession session) {
    RefreshSessionJpaEntity entity = new RefreshSessionJpaEntity();
    entity.id = session.id();
    entity.userId = session.userId();
    entity.familyId = session.familyId();
    entity.tokenHash = session.tokenHash();
    entity.expiresAt = session.expiresAt();
    entity.revokedAt = session.revokedAt();
    entity.replacedBySessionId = session.replacedBySessionId();
    entity.createdAt = session.createdAt();
    return entity;
  }

  RefreshSession toDomain() {
    return new RefreshSession(
        id, userId, familyId, tokenHash, expiresAt, revokedAt, replacedBySessionId, createdAt);
  }
}
