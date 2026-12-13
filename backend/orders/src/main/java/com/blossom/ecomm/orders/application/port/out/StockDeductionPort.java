package com.blossom.ecomm.orders.application.port.out;

import java.util.Map;
import java.util.UUID;

public interface StockDeductionPort {

  /**
   * Deducts every product or none, inside the caller's transaction.
   *
   * @throws com.blossom.ecomm.orders.domain.exception.InsufficientStockException when a product
   *     does not have enough units
   */
  void deduct(Map<UUID, Integer> quantities, UUID orderId, UUID customerId);
}
