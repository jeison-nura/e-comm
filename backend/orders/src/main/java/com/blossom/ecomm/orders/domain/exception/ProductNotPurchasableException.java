package com.blossom.ecomm.orders.domain.exception;

import java.util.List;
import java.util.UUID;

public class ProductNotPurchasableException extends RuntimeException {

  private final List<UUID> productIds;

  public ProductNotPurchasableException(List<UUID> productIds) {
    super("Some products do not exist or are no longer available");
    this.productIds = List.copyOf(productIds);
  }

  public List<UUID> productIds() {
    return productIds;
  }
}
