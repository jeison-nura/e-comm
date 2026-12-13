package com.blossom.ecomm.orders.domain.model;

import com.blossom.ecomm.orders.domain.exception.InvalidOrderException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Order(
    UUID id,
    UUID userId,
    List<OrderItem> items,
    BigDecimal total,
    OrderStatus status,
    Instant createdAt) {

  public Order {
    if (items == null || items.isEmpty()) {
      throw new InvalidOrderException("An order needs at least one item");
    }
    items = List.copyOf(items);
  }

  public static Order create(UUID id, UUID userId, List<OrderItem> items, Instant now) {
    BigDecimal total =
        items.stream().map(OrderItem::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    return new Order(id, userId, items, total, OrderStatus.CREATED, now);
  }
}
