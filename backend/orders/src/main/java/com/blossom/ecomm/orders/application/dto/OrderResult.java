package com.blossom.ecomm.orders.application.dto;

import com.blossom.ecomm.orders.domain.model.Order;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResult(
    UUID id, String status, BigDecimal total, Instant createdAt, List<Item> items) {

  public record Item(
      UUID productId, String productName, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {}

  public static OrderResult from(Order order) {
    return new OrderResult(
        order.id(),
        order.status().name(),
        order.total(),
        order.createdAt(),
        order.items().stream()
            .map(
                i ->
                    new Item(
                        i.productId(),
                        i.productNameSnapshot(),
                        i.quantity(),
                        i.unitPrice(),
                        i.subtotal()))
            .toList());
  }
}
