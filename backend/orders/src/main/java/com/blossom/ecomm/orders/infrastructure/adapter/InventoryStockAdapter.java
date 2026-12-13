package com.blossom.ecomm.orders.infrastructure.adapter;

import com.blossom.ecomm.inventory.application.dto.StockDeduction;
import com.blossom.ecomm.inventory.application.port.in.DeductStockUseCase;
import com.blossom.ecomm.inventory.application.port.in.InsufficientStockException;
import com.blossom.ecomm.orders.application.port.out.StockDeductionPort;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * In-process call to inventory, inside the order's transaction. Splitting inventory into a service
 * would also need a Saga, because that shared transaction would be gone (ADR 0001 and 0004).
 */
@Component
public class InventoryStockAdapter implements StockDeductionPort {

  private final DeductStockUseCase inventory;

  public InventoryStockAdapter(DeductStockUseCase inventory) {
    this.inventory = inventory;
  }

  @Override
  public void deduct(Map<UUID, Integer> quantities, UUID orderId, UUID customerId) {
    try {
      inventory.deduct(
          quantities.entrySet().stream()
              .map(e -> new StockDeduction(e.getKey(), e.getValue()))
              .toList(),
          orderId,
          customerId);
    } catch (InsufficientStockException e) {
      throw new com.blossom.ecomm.orders.domain.exception.InsufficientStockException(e.productId());
    }
  }
}
