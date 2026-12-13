package com.blossom.ecomm.orders.application.port.out;

import com.blossom.ecomm.orders.application.dto.OrderPage;
import com.blossom.ecomm.orders.domain.model.Order;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepositoryPort {
  Order save(Order order);

  Optional<Order> findByIdAndUserId(UUID orderId, UUID userId);

  /** Newest first. */
  OrderPage<Order> findByUserId(UUID userId, int page, int size);
}
