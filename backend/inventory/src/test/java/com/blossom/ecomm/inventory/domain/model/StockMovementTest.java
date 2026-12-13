package com.blossom.ecomm.inventory.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blossom.ecomm.inventory.domain.exception.InvalidStockOperationException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StockMovementTest {

  private final UUID id = UUID.randomUUID();

  @Test
  void restocksAddAndDeductionsSubtract() {
    assertThat(StockMovement.restock(id, 2, id, null, Instant.EPOCH).quantityDelta()).isEqualTo(2);
    assertThat(StockMovement.orderDeduction(id, 2, id, id, Instant.EPOCH).quantityDelta())
        .isEqualTo(-2);
  }

  @Test
  void rejectsZeroAndTheWrongSign() {
    for (int quantity : new int[] {0, -1}) {
      assertThatThrownBy(() -> StockMovement.restock(id, quantity, id, null, Instant.EPOCH))
          .isInstanceOf(InvalidStockOperationException.class);
      assertThatThrownBy(() -> StockMovement.orderDeduction(id, quantity, id, id, Instant.EPOCH))
          .isInstanceOf(InvalidStockOperationException.class);
    }
  }
}
