package com.blossom.ecomm.inventory.domain.model;

import com.blossom.ecomm.inventory.domain.exception.InvalidStockOperationException;
import java.time.Instant;
import java.util.UUID;

/** Audit entry: restocks have a positive delta, order deductions a negative one. */
public record StockMovement(
    UUID id,
    UUID productId,
    int quantityDelta,
    MovementType type,
    UUID referenceId,
    UUID createdBy,
    String note,
    Instant createdAt) {

  public StockMovement {
    boolean consistent =
        type == MovementType.RESTOCK ? quantityDelta > 0 : quantityDelta < 0;
    if (!consistent) {
      throw new InvalidStockOperationException("Quantity must be greater than zero");
    }
  }

  public static StockMovement restock(
      UUID productId, int quantity, UUID adminId, String note, Instant now) {
    return new StockMovement(
        UUID.randomUUID(), productId, quantity, MovementType.RESTOCK, null, adminId, note, now);
  }

  public static StockMovement orderDeduction(
      UUID productId, int quantity, UUID orderId, UUID customerId, Instant now) {
    return new StockMovement(
        UUID.randomUUID(),
        productId,
        -quantity,
        MovementType.ORDER_DEDUCTION,
        orderId,
        customerId,
        null,
        now);
  }
}
