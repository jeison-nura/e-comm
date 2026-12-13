package com.blossom.ecomm.orders.application.port.in;

import com.blossom.ecomm.orders.application.dto.CreateOrderCommand;
import com.blossom.ecomm.orders.application.dto.OrderResult;

public interface CreateOrderUseCase {
  OrderResult execute(CreateOrderCommand command);
}
