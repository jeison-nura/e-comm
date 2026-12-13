package com.blossom.ecomm.orders.infrastructure.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

public interface IdempotencyJpaRepository extends JpaRepository<IdempotencyJpaEntity, UUID> {

  @Modifying
  @Query("delete from IdempotencyJpaEntity r where r.createdAt < :limit")
  int deleteOlderThan(Instant limit);

  Optional<IdempotencyJpaEntity> findByUserIdAndIdempotencyKey(UUID userId, UUID idempotencyKey);

  @Modifying
  @NativeQuery(
      """
      INSERT INTO orders.idempotency_records
             (id, user_id, idempotency_key, request_hash, order_id, created_at)
      VALUES (:id, :userId, :key, :requestHash, :orderId, :now)
      ON CONFLICT (user_id, idempotency_key) DO NOTHING
      """)
  int claim(UUID id, UUID userId, UUID key, String requestHash, UUID orderId, Instant now);
}
