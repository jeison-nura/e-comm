package com.blossom.ecomm.orders.domain.exception;

import java.util.UUID;

public class InsufficientStockException extends RuntimeException {

  private final UUID productId;

  public InsufficientStockException(UUID productId) {
    super("Insufficient stock for product " + productId);
    this.productId = productId;
  }

  public UUID productId() {
    return productId;
  }
}
