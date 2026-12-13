package com.blossom.ecomm.catalog.domain.model;

import com.blossom.ecomm.catalog.domain.exception.InvalidProductException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Commercial product data. {@code version} is null until the product is first persisted. */
public record Product(
    UUID id,
    String name,
    String description,
    String category,
    BigDecimal price,
    boolean active,
    Instant createdAt,
    Instant updatedAt,
    Long version) {

  private static final BigDecimal MAX_PRICE = new BigDecimal("9999999999.99");

  public Product {
    Objects.requireNonNull(id);
    name = required(name, "Name", 150);
    description = required(description, "Description", 2000);
    category = required(category, "Category", 80);
    if (price == null || price.signum() <= 0) {
      throw new InvalidProductException("Price must be greater than zero");
    }
    if (price.stripTrailingZeros().scale() > 2 || price.compareTo(MAX_PRICE) > 0) {
      throw new InvalidProductException("Price must have at most 2 decimals and 10 integer digits");
    }
    price = price.setScale(2);
  }

  public static Product create(
      String name, String description, String category, BigDecimal price, Instant now) {
    return new Product(
        UUID.randomUUID(), name, description, category, price, true, now, now, null);
  }

  public Product update(
      String newName,
      String newDescription,
      String newCategory,
      BigDecimal newPrice,
      boolean newActive,
      Instant now) {
    return new Product(
        id, newName, newDescription, newCategory, newPrice, newActive, createdAt, now, version);
  }

  public Product deactivate(Instant now) {
    return update(name, description, category, price, false, now);
  }

  private static String required(String value, String field, int maxLength) {
    if (value == null || value.isBlank()) {
      throw new InvalidProductException(field + " is required");
    }
    String stripped = value.strip();
    if (stripped.length() > maxLength) {
      throw new InvalidProductException(field + " must be at most " + maxLength + " characters");
    }
    return stripped;
  }
}
