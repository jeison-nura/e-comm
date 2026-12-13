package com.blossom.ecomm.orders.application.port.out;

import com.blossom.ecomm.orders.application.dto.PurchasableProduct;
import java.util.List;
import java.util.UUID;

public interface ProductCatalogPort {

  /** Only existing and active products are returned. */
  List<PurchasableProduct> findPurchasable(List<UUID> productIds);
}
