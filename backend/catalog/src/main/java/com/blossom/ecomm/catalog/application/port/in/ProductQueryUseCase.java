package com.blossom.ecomm.catalog.application.port.in;

import com.blossom.ecomm.catalog.application.dto.PageResult;
import com.blossom.ecomm.catalog.application.dto.ProductSnapshot;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Public contract consumed by inventory and orders. */
public interface ProductQueryUseCase {

  /** Only existing and active products are returned. */
  List<ProductSnapshot> findPurchasableProducts(List<UUID> productIds);

  Optional<ProductSnapshot> findProduct(UUID productId);

  /** All products, ordered by name. */
  PageResult<ProductSnapshot> listProducts(int page, int size);
}
