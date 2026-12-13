package com.blossom.ecomm.catalog.application.port.in;

import com.blossom.ecomm.catalog.application.dto.PageResult;
import com.blossom.ecomm.catalog.application.dto.ProductDetails;
import com.blossom.ecomm.catalog.application.dto.ProductSearch;
import java.math.BigDecimal;
import java.util.UUID;

public interface ProductManagementUseCase {

  ProductDetails create(String name, String description, String category, BigDecimal price);

  ProductDetails update(
      UUID id,
      String name,
      String description,
      String category,
      BigDecimal price,
      boolean active,
      long expectedVersion);

  void deactivate(UUID id);

  ProductDetails get(UUID id, boolean includeInactive);

  PageResult<ProductDetails> search(ProductSearch search);
}
