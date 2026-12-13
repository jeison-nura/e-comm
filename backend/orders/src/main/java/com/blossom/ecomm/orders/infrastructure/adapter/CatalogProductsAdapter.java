package com.blossom.ecomm.orders.infrastructure.adapter;

import com.blossom.ecomm.catalog.application.port.in.ProductQueryUseCase;
import com.blossom.ecomm.orders.application.dto.PurchasableProduct;
import com.blossom.ecomm.orders.application.port.out.ProductCatalogPort;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** In-process call to catalog. As a separate service, only this class would change. */
@Component
public class CatalogProductsAdapter implements ProductCatalogPort {

  private final ProductQueryUseCase catalog;

  public CatalogProductsAdapter(ProductQueryUseCase catalog) {
    this.catalog = catalog;
  }

  @Override
  public List<PurchasableProduct> findPurchasable(List<UUID> productIds) {
    return catalog.findPurchasableProducts(productIds).stream()
        .map(p -> new PurchasableProduct(p.id(), p.name(), p.price()))
        .toList();
  }
}
