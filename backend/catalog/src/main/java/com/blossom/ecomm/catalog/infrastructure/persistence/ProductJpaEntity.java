package com.blossom.ecomm.catalog.infrastructure.persistence;

import com.blossom.ecomm.catalog.domain.model.Product;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(schema = "catalog", name = "products")
public class ProductJpaEntity extends CatalogBaseJpaEntity {

  private String name;
  private String description;
  private String category;
  private BigDecimal price;
  private boolean active;

  protected ProductJpaEntity() {}

  static ProductJpaEntity from(Product product) {
    ProductJpaEntity entity = new ProductJpaEntity();
    entity.id = product.id();
    entity.createdAt = product.createdAt();
    entity.updatedAt = product.updatedAt();
    entity.version = product.version();
    entity.name = product.name();
    entity.description = product.description();
    entity.category = product.category();
    entity.price = product.price();
    entity.active = product.active();
    return entity;
  }

  Product toDomain() {
    return new Product(
        id, name, description, category, price, active, createdAt, updatedAt, version);
  }
}
