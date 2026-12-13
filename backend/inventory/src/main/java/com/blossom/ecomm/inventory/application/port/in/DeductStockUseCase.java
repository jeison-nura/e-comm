package com.blossom.ecomm.inventory.application.port.in;

import com.blossom.ecomm.inventory.application.dto.StockDeduction;
import java.util.List;
import java.util.UUID;

/** Public contract consumed by orders. */
public interface DeductStockUseCase {

  /**
   * Deducts all lines or none. Joins the caller's transaction, so a failure rolls back the whole
   * unit of work.
   */
  void deduct(List<StockDeduction> deductions, UUID orderId, UUID customerId);
}
