package com.blossom.ecomm.inventory.infrastructure.adapter;

import com.blossom.ecomm.catalog.application.dto.PageResult;
import com.blossom.ecomm.catalog.application.dto.ProductSnapshot;
import com.blossom.ecomm.catalog.application.port.in.ProductQueryUseCase;
import com.blossom.ecomm.inventory.application.dto.StockPage;
import com.blossom.ecomm.inventory.application.dto.StockedProduct;
import com.blossom.ecomm.inventory.application.port.out.ProductLookupPort;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** In-process call to catalog. As a separate service, only this class would change. */
@Component
public class CatalogLookupAdapter implements ProductLookupPort {

  private final ProductQueryUseCase catalog;

  public CatalogLookupAdapter(ProductQueryUseCase catalog) {
    this.catalog = catalog;
  }

  @Override
  public Optional<StockedProduct> findProduct(UUID productId) {
    return catalog.findProduct(productId).map(CatalogLookupAdapter::toStocked);
  }

  @Override
  public StockPage<StockedProduct> listProducts(int page, int size) {
    PageResult<ProductSnapshot> found = catalog.listProducts(page, size);
    return new StockPage<>(
        found.content().stream().map(CatalogLookupAdapter::toStocked).toList(),
        found.page(),
        found.size(),
        found.totalElements(),
        found.totalPages());
  }

  private static StockedProduct toStocked(ProductSnapshot p) {
    return new StockedProduct(p.id(), p.name(), p.active());
  }
}
