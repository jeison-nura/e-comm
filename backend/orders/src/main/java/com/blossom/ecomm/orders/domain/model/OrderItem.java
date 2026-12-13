package com.blossom.ecomm.orders.domain.model;

import com.blossom.ecomm.orders.domain.exception.InvalidOrderException;
import java.math.BigDecimal;
import java.util.UUID;

/** Line with name and unit price snapshotted at purchase time. */
public record OrderItem(
    UUID id, UUID productId, String productNameSnapshot, int quantity, BigDecimal unitPrice) {

  public OrderItem {
    if (quantity < 1) {
      throw new InvalidOrderException("Quantity must be greater than zero");
    }
    if (unitPrice == null || unitPrice.signum() <= 0) {
      throw new InvalidOrderException("Unit price must be greater than zero");
    }
  }

  public static OrderItem of(UUID productId, String name, int quantity, BigDecimal unitPrice) {
    return new OrderItem(UUID.randomUUID(), productId, name, quantity, unitPrice);
  }

  public BigDecimal subtotal() {
    return unitPrice.multiply(BigDecimal.valueOf(quantity));
  }
}
