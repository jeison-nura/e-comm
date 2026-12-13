package com.blossom.ecomm.inventory.infrastructure.adapter;

import com.blossom.ecomm.inventory.application.port.out.InventoryTransactionPort;
import com.blossom.ecomm.inventory.application.port.out.ProductLookupPort;
import com.blossom.ecomm.inventory.application.port.out.StockRepositoryPort;
import com.blossom.ecomm.inventory.application.usecase.InventoryService;
import java.time.Clock;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class InventoryConfiguration {

  @Bean
  InventoryTransactionPort inventoryTransaction(PlatformTransactionManager manager) {
    // Default propagation REQUIRED: deductions join the order transaction.
    TransactionTemplate template = new TransactionTemplate(manager);
    return new InventoryTransactionPort() {
      @Override
      public <T> T execute(Supplier<T> work) {
        return template.execute(status -> work.get());
      }
    };
  }

  /** Exposed once; it satisfies both ManageInventoryUseCase and DeductStockUseCase. */
  @Bean
  InventoryService inventoryService(
      StockRepositoryPort stock,
      ProductLookupPort catalog,
      InventoryTransactionPort inventoryTransaction,
      @Value("${app.inventory.max-restock}") int maxRestock,
      @Value("${app.inventory.movement-limit}") int movementLimit,
      @Value("${app.inventory.max-availability-ids}") int maxAvailabilityIds) {
    return new InventoryService(
        stock,
        catalog,
        inventoryTransaction,
        Clock.systemUTC(),
        maxRestock,
        movementLimit,
        maxAvailabilityIds);
  }
}
