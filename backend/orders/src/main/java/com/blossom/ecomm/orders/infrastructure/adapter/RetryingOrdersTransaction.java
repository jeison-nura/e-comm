package com.blossom.ecomm.orders.infrastructure.adapter;

import com.blossom.ecomm.orders.application.port.out.OrdersTransactionPort;
import java.util.function.Supplier;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Deadlocks and lock timeouts roll the whole transaction back, so re-running it is safe. */
public class RetryingOrdersTransaction implements OrdersTransactionPort {

  private final TransactionTemplate template;
  private final int maxAttempts;

  public RetryingOrdersTransaction(PlatformTransactionManager manager, int maxAttempts) {
    this.template = new TransactionTemplate(manager);
    this.maxAttempts = maxAttempts;
  }

  @Override
  public <T> T execute(Supplier<T> work) {
    for (int attempt = 1; attempt < maxAttempts; attempt++) {
      try {
        return template.execute(status -> work.get());
      } catch (PessimisticLockingFailureException e) {
        // Rolled back completely: try again.
      }
    }
    // Last attempt: a failure now reaches the caller.
    return template.execute(status -> work.get());
  }
}
