package com.blossom.ecomm.orders.application.dto;

import java.util.List;
import java.util.UUID;

public record CreateOrderCommand(UUID customerId, UUID idempotencyKey, List<Line> lines) {
  public record Line(UUID productId, int quantity) {}
}
