package com.blossom.ecomm.catalog.application.dto;

import com.blossom.ecomm.catalog.domain.model.Product;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductDetails(
    UUID id,
    String name,
    String description,
    String category,
    BigDecimal price,
    boolean active,
    Instant createdAt,
    Instant updatedAt,
    long version) {

  public static ProductDetails from(Product p) {
    return new ProductDetails(
        p.id(),
        p.name(),
        p.description(),
        p.category(),
        p.price(),
        p.active(),
        p.createdAt(),
        p.updatedAt(),
        p.version());
  }
}
