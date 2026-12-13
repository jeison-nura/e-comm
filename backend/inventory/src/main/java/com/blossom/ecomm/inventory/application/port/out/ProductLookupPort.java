package com.blossom.ecomm.inventory.application.port.out;

import com.blossom.ecomm.inventory.application.dto.StockPage;
import com.blossom.ecomm.inventory.application.dto.StockedProduct;
import java.util.Optional;
import java.util.UUID;

public interface ProductLookupPort {

  Optional<StockedProduct> findProduct(UUID productId);

  /** All products, ordered by name. */
  StockPage<StockedProduct> listProducts(int page, int size);
}
