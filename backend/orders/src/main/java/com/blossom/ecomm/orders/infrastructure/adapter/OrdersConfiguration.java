package com.blossom.ecomm.orders.infrastructure.adapter;

import com.blossom.ecomm.orders.application.port.out.IdempotencyRepositoryPort;
import com.blossom.ecomm.orders.application.port.out.OrderRepositoryPort;
import com.blossom.ecomm.orders.application.port.out.OrdersTransactionPort;
import com.blossom.ecomm.orders.application.port.out.ProductCatalogPort;
import com.blossom.ecomm.orders.application.port.out.StockDeductionPort;
import com.blossom.ecomm.orders.application.usecase.OrderService;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class OrdersConfiguration {

  @Bean
  OrdersTransactionPort ordersTransaction(
      PlatformTransactionManager manager,
      @Value("${app.orders.transaction-attempts}") int attempts) {
    return new RetryingOrdersTransaction(manager, attempts);
  }

  /** Exposed once; it satisfies both CreateOrderUseCase and OrderQueryUseCase. */
  @Bean
  OrderService orderService(
      OrderRepositoryPort orders,
      IdempotencyRepositoryPort idempotency,
      ProductCatalogPort catalog,
      StockDeductionPort stock,
      OrdersTransactionPort ordersTransaction,
      @Value("${app.orders.max-lines}") int maxLines,
      @Value("${app.orders.max-quantity}") int maxQuantity) {
    return new OrderService(
        orders, idempotency, catalog, stock, ordersTransaction, Clock.systemUTC(), maxLines, maxQuantity);
  }
}
