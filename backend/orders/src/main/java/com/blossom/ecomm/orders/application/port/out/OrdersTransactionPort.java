package com.blossom.ecomm.orders.application.port.out;

import java.util.function.Supplier;

public interface OrdersTransactionPort {
  /** Runs the work atomically; transient lock failures are retried a bounded number of times. */
  <T> T execute(Supplier<T> work);
}
