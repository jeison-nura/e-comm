package com.blossom.ecomm.catalog.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** Persistence superclass of this bounded context; a null {@code version} marks a new row. */
@MappedSuperclass
public abstract class CatalogBaseJpaEntity {

  @Id UUID id;

  @Column(name = "created_at", nullable = false, updatable = false)
  Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  Instant updatedAt;

  @Version Long version;
}
