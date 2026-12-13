package com.blossom.ecomm.orders.application.port.out;

import com.blossom.ecomm.orders.application.dto.IdempotencyRecord;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface IdempotencyRepositoryPort {

  /**
   * Reserves the key inside the current transaction. A concurrent holder of the same key makes this
   * call wait; false means that holder committed.
   */
  boolean claim(UUID userId, UUID key, String requestHash, UUID orderId, Instant now);

  Optional<IdempotencyRecord> find(UUID userId, UUID key);
}
