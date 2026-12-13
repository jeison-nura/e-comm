package com.blossom.ecomm.catalog.application.port.out;

import com.blossom.ecomm.catalog.application.dto.PageResult;
import com.blossom.ecomm.catalog.application.dto.ProductSearch;
import com.blossom.ecomm.catalog.domain.model.Product;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepositoryPort {
  /** Inserts or updates, honoring optimistic locking through {@link Product#version()}. */
  Product save(Product product);

  Optional<Product> findById(UUID id);

  List<Product> findAllByIds(List<UUID> ids);

  PageResult<Product> search(ProductSearch search);
}
