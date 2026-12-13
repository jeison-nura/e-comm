package com.blossom.ecomm.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.blossom.ecomm.catalog.application.dto.PageResult;
import com.blossom.ecomm.catalog.application.dto.ProductDetails;
import com.blossom.ecomm.catalog.application.port.in.ProductManagementUseCase;
import com.blossom.ecomm.catalog.application.port.in.ProductQueryUseCase;
import com.blossom.ecomm.inventory.application.port.in.ManageInventoryUseCase;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DemoDataSeederTest {

  private final ProductQueryUseCase products = mock(ProductQueryUseCase.class);
  private final ProductManagementUseCase catalog = mock(ProductManagementUseCase.class);
  private final ManageInventoryUseCase inventory = mock(ManageInventoryUseCase.class);
  private final DemoDataSeeder seeder = new DemoDataSeeder(products, catalog, inventory);

  @Test
  void loadsEveryProductAndStocksAllButTheSoldOutOne() throws IOException {
    catalogHolds(0);
    ProductDetails created =
        new ProductDetails(UUID.randomUUID(), "x", "x", "x", null, true, null, null, 0);
    when(catalog.create(anyString(), anyString(), anyString(), any())).thenReturn(created);

    seeder.run(null);

    verify(catalog, times(13)).create(anyString(), anyString(), anyString(), any());
    verify(inventory, times(12)).restock(any(), anyInt(), anyString(), any());
  }

  @Test
  void leavesAnExistingCatalogAlone() throws IOException {
    catalogHolds(1);

    seeder.run(null);

    verifyNoInteractions(catalog, inventory);
  }

  private void catalogHolds(long total) {
    when(products.listProducts(0, 1)).thenReturn(new PageResult<>(List.of(), 0, 1, total, 0));
  }
}
