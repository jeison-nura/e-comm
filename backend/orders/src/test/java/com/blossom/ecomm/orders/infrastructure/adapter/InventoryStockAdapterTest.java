package com.blossom.ecomm.orders.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.blossom.ecomm.inventory.application.dto.StockDeduction;
import com.blossom.ecomm.inventory.application.port.in.DeductStockUseCase;
import com.blossom.ecomm.inventory.application.port.in.InsufficientStockException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InventoryStockAdapterTest {

  private final DeductStockUseCase inventory = mock(DeductStockUseCase.class);
  private final InventoryStockAdapter adapter = new InventoryStockAdapter(inventory);
  private final UUID product = UUID.randomUUID();
  private final UUID order = UUID.randomUUID();
  private final UUID customer = UUID.randomUUID();

  @Test
  void passesTheLinesToInventory() {
    adapter.deduct(Map.of(product, 2), order, customer);

    verify(inventory).deduct(List.of(new StockDeduction(product, 2)), order, customer);
  }

  @Test
  void translatesAShortageIntoTheOrdersError() {
    doThrow(new InsufficientStockException(product))
        .when(inventory)
        .deduct(any(), any(), any());

    assertThatThrownBy(() -> adapter.deduct(Map.of(product, 2), order, customer))
        .isInstanceOf(com.blossom.ecomm.orders.domain.exception.InsufficientStockException.class)
        .hasMessageContaining(product.toString());
  }
}
