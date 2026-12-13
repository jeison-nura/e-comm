package com.blossom.ecomm.catalog.presentation.rest;

import com.blossom.ecomm.catalog.application.dto.PageResult;
import com.blossom.ecomm.catalog.application.dto.ProductDetails;
import com.blossom.ecomm.catalog.application.dto.ProductSearch;
import com.blossom.ecomm.catalog.application.port.in.ProductManagementUseCase;
import com.blossom.ecomm.catalog.presentation.request.ProductRequest;
import com.blossom.ecomm.catalog.presentation.request.UpdateProductRequest;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProductController {

  private final ProductManagementUseCase products;

  public ProductController(ProductManagementUseCase products) {
    this.products = products;
  }

  @GetMapping("/api/products")
  public PageResult<ProductDetails> search(
      @RequestParam(required = false) String name,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) BigDecimal minPrice,
      @RequestParam(required = false) BigDecimal maxPrice,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "12") int size,
      @RequestParam(defaultValue = "name,asc") String sort) {
    return search(name, category, minPrice, maxPrice, false, page, size, sort);
  }

  @GetMapping("/api/products/{id}")
  public ProductDetails get(@PathVariable UUID id) {
    return products.get(id, false);
  }

  /** Includes inactive products. */
  @GetMapping("/api/admin/products")
  @PreAuthorize("hasRole('ADMIN')")
  public PageResult<ProductDetails> adminSearch(
      @RequestParam(required = false) String name,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) BigDecimal minPrice,
      @RequestParam(required = false) BigDecimal maxPrice,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "name,asc") String sort) {
    return search(name, category, minPrice, maxPrice, true, page, size, sort);
  }

  @GetMapping("/api/admin/products/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ProductDetails adminGet(@PathVariable UUID id) {
    return products.get(id, true);
  }

  @PostMapping("/api/products")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<ProductDetails> create(@Valid @RequestBody ProductRequest request) {
    ProductDetails created =
        products.create(
            request.name(), request.description(), request.category(), request.price());
    return ResponseEntity.created(URI.create("/api/products/" + created.id())).body(created);
  }

  @PutMapping("/api/products/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ProductDetails update(
      @PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request) {
    return products.update(
        id,
        request.name(),
        request.description(),
        request.category(),
        request.price(),
        request.active(),
        request.version());
  }

  @DeleteMapping("/api/products/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
    products.deactivate(id);
    return ResponseEntity.noContent().build();
  }

  private PageResult<ProductDetails> search(
      String name,
      String category,
      BigDecimal minPrice,
      BigDecimal maxPrice,
      boolean includeInactive,
      int page,
      int size,
      String sort) {
    String[] parts = sort.split(",", 2);
    boolean ascending = parts.length < 2 || !parts[1].equalsIgnoreCase("desc");
    return products.search(
        new ProductSearch(
            name, category, minPrice, maxPrice, includeInactive, page, size, parts[0], ascending));
  }
}
