package com.blossom.ecomm.inventory.domain.exception;

import java.util.UUID;

public class UnknownProductException extends RuntimeException {
  public UnknownProductException(UUID productId) {
    super("Product not found: " + productId);
  }
}
