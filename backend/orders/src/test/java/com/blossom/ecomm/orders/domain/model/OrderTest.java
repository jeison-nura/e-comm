package com.blossom.ecomm.orders.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blossom.ecomm.orders.domain.exception.InvalidOrderException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderTest {

  private final UUID id = UUID.randomUUID();

  @Test
  void totalsItsLines() {
    OrderItem line = OrderItem.of(id, "Mug", 3, new BigDecimal("2.50"));

    assertThat(Order.create(id, id, List.of(line), Instant.EPOCH).total())
        .isEqualByComparingTo("7.50");
  }

  @Test
  void rejectsEmptyOrdersAndInvalidLines() {
    assertThatThrownBy(() -> Order.create(id, id, List.of(), Instant.EPOCH))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(
            () -> new Order(id, id, null, BigDecimal.ONE, OrderStatus.CREATED, Instant.EPOCH))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> OrderItem.of(id, "Mug", 0, BigDecimal.ONE))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> OrderItem.of(id, "Mug", 1, null))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> OrderItem.of(id, "Mug", 1, BigDecimal.ZERO))
        .isInstanceOf(InvalidOrderException.class);
  }
}
