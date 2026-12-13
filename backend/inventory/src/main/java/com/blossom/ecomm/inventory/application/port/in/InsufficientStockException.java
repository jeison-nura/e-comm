package com.blossom.ecomm.inventory.application.port.in;

import java.util.UUID;

/** Part of the {@link DeductStockUseCase} contract: consumers translate it into their own error. */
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
