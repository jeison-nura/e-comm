package com.blossom.ecomm.orders.application.port.in;

import com.blossom.ecomm.orders.application.dto.OrderPage;
import com.blossom.ecomm.orders.application.dto.OrderResult;
import java.util.UUID;

/** Every query is scoped to the owner. */
public interface OrderQueryUseCase {
  OrderPage<OrderResult> history(UUID customerId, int page, int size);

  OrderResult get(UUID customerId, UUID orderId);
}
