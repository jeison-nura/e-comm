package com.blossom.ecomm.orders.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.transaction.PlatformTransactionManager;

class RetryingOrdersTransactionTest {

  private final RetryingOrdersTransaction transaction =
      new RetryingOrdersTransaction(mock(PlatformTransactionManager.class), 3);

  @Test
  void retriesTransientLockFailures() {
    AtomicInteger attempts = new AtomicInteger();

    String result =
        transaction.execute(
            () -> {
              if (attempts.incrementAndGet() < 3) {
                throw new CannotAcquireLockException("deadlock");
              }
              return "ok";
            });

    assertThat(result).isEqualTo("ok");
    assertThat(attempts).hasValue(3);
  }

  @Test
  void givesUpAfterTheMaximumNumberOfAttempts() {
    AtomicInteger attempts = new AtomicInteger();

    assertThatThrownBy(
            () ->
                transaction.execute(
                    () -> {
                      attempts.incrementAndGet();
                      throw new CannotAcquireLockException("deadlock");
                    }))
        .isInstanceOf(CannotAcquireLockException.class);
    assertThat(attempts).hasValue(3);
  }
}
