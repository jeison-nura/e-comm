package com.blossom.ecomm.catalog.application.dto;

import com.blossom.ecomm.catalog.domain.exception.InvalidProductException;
import java.math.BigDecimal;
import java.util.Set;

public record ProductSearch(
    String name,
    String category,
    BigDecimal minPrice,
    BigDecimal maxPrice,
    boolean includeInactive,
    int page,
    int size,
    String sortBy,
    boolean ascending) {

  private static final Set<String> SORTABLE = Set.of("name", "price", "category", "createdAt");

  public ProductSearch {
    if (page < 0 || size < 1 || size > 100) {
      throw new InvalidProductException("page must be >= 0 and size between 1 and 100");
    }
    if (!SORTABLE.contains(sortBy)) {
      throw new InvalidProductException("sort must be one of " + SORTABLE);
    }
    if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
      throw new InvalidProductException("minPrice must not exceed maxPrice");
    }
  }
}
