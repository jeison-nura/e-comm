package com.blossom.ecomm.orders.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "orders", name = "idempotency_records")
public class IdempotencyJpaEntity {

  @Id private UUID id;

  @Column(name = "user_id")
  private UUID userId;

  @Column(name = "idempotency_key")
  private UUID idempotencyKey;

  @Column(name = "request_hash")
  private String requestHash;

  @Column(name = "order_id")
  private UUID orderId;

  @Column(name = "created_at")
  private Instant createdAt;

  protected IdempotencyJpaEntity() {}

  String requestHash() {
    return requestHash;
  }

  UUID orderId() {
    return orderId;
  }
}
