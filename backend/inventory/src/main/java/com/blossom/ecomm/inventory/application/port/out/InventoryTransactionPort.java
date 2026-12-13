package com.blossom.ecomm.inventory.application.port.out;

import java.util.function.Supplier;

public interface InventoryTransactionPort {
  /** Joins the current transaction, or starts one. */
  <T> T execute(Supplier<T> work);
}
