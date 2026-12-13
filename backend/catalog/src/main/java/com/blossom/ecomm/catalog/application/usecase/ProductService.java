package com.blossom.ecomm.catalog.application.usecase;

import com.blossom.ecomm.catalog.application.dto.PageResult;
import com.blossom.ecomm.catalog.application.dto.ProductDetails;
import com.blossom.ecomm.catalog.application.dto.ProductSearch;
import com.blossom.ecomm.catalog.application.dto.ProductSnapshot;
import com.blossom.ecomm.catalog.application.port.in.ProductManagementUseCase;
import com.blossom.ecomm.catalog.application.port.in.ProductQueryUseCase;
import com.blossom.ecomm.catalog.application.port.out.ProductRepositoryPort;
import com.blossom.ecomm.catalog.domain.exception.ProductNotFoundException;
import com.blossom.ecomm.catalog.domain.exception.ProductVersionConflictException;
import com.blossom.ecomm.catalog.domain.model.Product;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Single-aggregate writes: the repository save is already atomic. */
public class ProductService implements ProductManagementUseCase, ProductQueryUseCase {

  private final ProductRepositoryPort products;
  private final Clock clock;

  public ProductService(ProductRepositoryPort products, Clock clock) {
    this.products = products;
    this.clock = clock;
  }

  @Override
  public ProductDetails create(
      String name, String description, String category, BigDecimal price) {
    return ProductDetails.from(
        products.save(Product.create(name, description, category, price, clock.instant())));
  }

  @Override
  public ProductDetails update(
      UUID id,
      String name,
      String description,
      String category,
      BigDecimal price,
      boolean active,
      long expectedVersion) {
    Product current = require(id);
    if (current.version() != expectedVersion) {
      throw new ProductVersionConflictException();
    }
    return ProductDetails.from(
        products.save(
            current.update(name, description, category, price, active, clock.instant())));
  }

  @Override
  public void deactivate(UUID id) {
    Product current = require(id);
    if (current.active()) {
      products.save(current.deactivate(clock.instant()));
    }
  }

  @Override
  public ProductDetails get(UUID id, boolean includeInactive) {
    Product product = require(id);
    if (!includeInactive && !product.active()) {
      throw new ProductNotFoundException(id);
    }
    return ProductDetails.from(product);
  }

  @Override
  public PageResult<ProductDetails> search(ProductSearch search) {
    return products.search(search).map(ProductDetails::from);
  }

  @Override
  public List<ProductSnapshot> findPurchasableProducts(List<UUID> productIds) {
    return products.findAllByIds(productIds).stream()
        .filter(Product::active)
        .map(ProductService::snapshot)
        .toList();
  }

  @Override
  public Optional<ProductSnapshot> findProduct(UUID productId) {
    return products.findById(productId).map(ProductService::snapshot);
  }

  @Override
  public PageResult<ProductSnapshot> listProducts(int page, int size) {
    ProductSearch all =
        new ProductSearch(null, null, null, null, true, page, size, "name", true);
    return products.search(all).map(ProductService::snapshot);
  }

  private Product require(UUID id) {
    return products.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
  }

  private static ProductSnapshot snapshot(Product p) {
    return new ProductSnapshot(p.id(), p.name(), p.price(), p.active());
  }
}
