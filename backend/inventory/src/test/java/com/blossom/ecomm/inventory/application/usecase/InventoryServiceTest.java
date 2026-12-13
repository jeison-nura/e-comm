package com.blossom.ecomm.inventory.application.usecase;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecomm.inventory.application.dto.StockDeduction;
import com.blossom.ecomm.inventory.application.port.in.InsufficientStockException;
import com.blossom.ecomm.inventory.application.port.out.InventoryTransactionPort;
import com.blossom.ecomm.inventory.application.port.out.ProductLookupPort;
import com.blossom.ecomm.inventory.application.port.out.StockRepositoryPort;
import com.blossom.ecomm.inventory.domain.exception.InvalidStockOperationException;
import com.blossom.ecomm.inventory.domain.exception.UnknownProductException;
import java.time.Clock;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

  @Mock StockRepositoryPort stock;
  @Mock ProductLookupPort catalog;

  private final UUID first = new UUID(0, 1);
  private final UUID second = new UUID(0, 2);

  private InventoryService service() {
    InventoryTransactionPort direct =
        new InventoryTransactionPort() {
          @Override
          public <T> T execute(Supplier<T> work) {
            return work.get();
          }
        };
    return new InventoryService(stock, catalog, direct, Clock.systemUTC(), 1000, 50, 100);
  }

  @Test
  void deductsInProductIdOrderRegardlessOfRequestOrder() {
    when(stock.tryDeduct(first, 1)).thenReturn(true);
    when(stock.tryDeduct(second, 2)).thenReturn(true);

    service()
        .deduct(
            List.of(new StockDeduction(second, 2), new StockDeduction(first, 1)),
            UUID.randomUUID(),
            UUID.randomUUID());

    var order = inOrder(stock);
    order.verify(stock).tryDeduct(first, 1);
    order.verify(stock).tryDeduct(second, 2);
  }

  @Test
  void stopsAtTheFirstLineWithoutStock() {
    assertThatThrownBy(
            () ->
                service()
                    .deduct(
                        List.of(new StockDeduction(first, 1)),
                        UUID.randomUUID(),
                        UUID.randomUUID()))
        .isInstanceOf(InsufficientStockException.class);
    verify(stock, never()).recordMovement(any());
  }

  @Test
  void rejectsInvalidQuantitiesUnknownProductsAndHugeAvailabilityRequests() {
    assertThatThrownBy(
            () ->
                service()
                    .deduct(
                        List.of(new StockDeduction(first, 0)),
                        UUID.randomUUID(),
                        UUID.randomUUID()))
        .isInstanceOf(InvalidStockOperationException.class);
    assertThatThrownBy(() -> service().get(first)).isInstanceOf(UnknownProductException.class);
    assertThatThrownBy(() -> service().availability(Collections.nCopies(101, first)))
        .isInstanceOf(InvalidStockOperationException.class);
  }

  @Test
  void refusesARestockAboveTheConfiguredMaximum() {
    assertThatThrownBy(() -> service().restock(first, 1001, null, second))
        .isInstanceOf(com.blossom.ecomm.inventory.domain.exception.InvalidStockOperationException.class);
  }
}
