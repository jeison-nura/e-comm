package com.blossom.ecomm.identity.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/**
 * Persistence superclass of this bounded context (JPA entities are never shared across contexts).
 * {@code version} stays null until first persisted, which is how Spring Data detects new rows.
 */
@MappedSuperclass
public abstract class IdentityBaseJpaEntity {

  @Id UUID id;

  @Column(name = "created_at", nullable = false, updatable = false)
  Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  Instant updatedAt;

  @Version Long version;
}
