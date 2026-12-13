package com.blossom.ecomm.inventory.application.usecase;

import com.blossom.ecomm.inventory.application.dto.Availability;
import com.blossom.ecomm.inventory.application.dto.StockDeduction;
import com.blossom.ecomm.inventory.application.dto.StockLevel;
import com.blossom.ecomm.inventory.application.dto.StockPage;
import com.blossom.ecomm.inventory.application.dto.StockedProduct;
import com.blossom.ecomm.inventory.application.port.in.DeductStockUseCase;
import com.blossom.ecomm.inventory.application.port.in.InsufficientStockException;
import com.blossom.ecomm.inventory.application.port.in.ManageInventoryUseCase;
import com.blossom.ecomm.inventory.application.port.out.InventoryTransactionPort;
import com.blossom.ecomm.inventory.application.port.out.ProductLookupPort;
import com.blossom.ecomm.inventory.application.port.out.StockRepositoryPort;
import com.blossom.ecomm.inventory.domain.exception.InvalidStockOperationException;
import com.blossom.ecomm.inventory.domain.exception.UnknownProductException;
import com.blossom.ecomm.inventory.domain.model.StockMovement;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

public class InventoryService implements ManageInventoryUseCase, DeductStockUseCase {

  private final StockRepositoryPort stock;
  private final ProductLookupPort catalog;
  private final InventoryTransactionPort transaction;
  private final Clock clock;
  private final int maxRestock;
  private final int movementLimit;
  private final int maxAvailabilityIds;

  public InventoryService(
      StockRepositoryPort stock,
      ProductLookupPort catalog,
      InventoryTransactionPort transaction,
      Clock clock,
      int maxRestock,
      int movementLimit,
      int maxAvailabilityIds) {
    this.stock = stock;
    this.catalog = catalog;
    this.transaction = transaction;
    this.clock = clock;
    this.maxRestock = maxRestock;
    this.movementLimit = movementLimit;
    this.maxAvailabilityIds = maxAvailabilityIds;
  }

  @Override
  public void deduct(List<StockDeduction> deductions, UUID orderId, UUID customerId) {
    // Rows are always locked in product id order, which prevents deadlocks between orders.
    TreeMap<UUID, Integer> ordered = new TreeMap<>();
    for (StockDeduction line : deductions) {
      if (line.quantity() <= 0) {
        throw new InvalidStockOperationException("Quantity must be greater than zero");
      }
      ordered.merge(line.productId(), line.quantity(), Math::addExact);
    }
    transaction.execute(
        () -> {
          ordered.forEach((productId, qty) -> deductLine(productId, qty, orderId, customerId));
          return null;
        });
  }

  private void deductLine(UUID productId, int quantity, UUID orderId, UUID customerId) {
    if (!stock.tryDeduct(productId, quantity)) {
      throw new InsufficientStockException(productId);
    }
    stock.recordMovement(
        StockMovement.orderDeduction(productId, quantity, orderId, customerId, clock.instant()));
  }

  @Override
  public StockLevel restock(UUID productId, int quantity, String note, UUID adminId) {
    if (quantity > maxRestock) {
      throw new InvalidStockOperationException("Quantity must be at most " + maxRestock);
    }
    StockedProduct product = require(productId);
    StockMovement movement =
        StockMovement.restock(productId, quantity, adminId, note, clock.instant());
    return transaction.execute(
        () -> {
          stock.increase(productId, quantity);
          stock.recordMovement(movement);
          return level(product, stock.findQuantities(List.of(productId)));
        });
  }

  @Override
  public StockPage<StockLevel> list(int page, int size) {
    StockPage<StockedProduct> products = catalog.listProducts(page, size);
    Map<UUID, Integer> quantities =
        stock.findQuantities(products.content().stream().map(StockedProduct::id).toList());
    return products.map(p -> level(p, quantities));
  }

  @Override
  public StockLevel get(UUID productId) {
    return level(require(productId), stock.findQuantities(List.of(productId)));
  }

  @Override
  public List<StockMovement> recentMovements(UUID productId) {
    require(productId);
    return stock.findRecentMovements(productId, movementLimit);
  }

  @Override
  public List<Availability> availability(List<UUID> productIds) {
    if (productIds.size() > maxAvailabilityIds) {
      throw new InvalidStockOperationException(
          "At most " + maxAvailabilityIds + " products per request");
    }
    Map<UUID, Integer> quantities = stock.findQuantities(productIds);
    return productIds.stream()
        .map(
            id -> {
              int quantity = quantities.getOrDefault(id, 0);
              return new Availability(id, quantity > 0, quantity);
            })
        .toList();
  }

  private StockedProduct require(UUID productId) {
    return catalog
        .findProduct(productId)
        .orElseThrow(() -> new UnknownProductException(productId));
  }

  private static StockLevel level(StockedProduct product, Map<UUID, Integer> quantities) {
    return new StockLevel(
        product.id(), product.name(), product.active(), quantities.getOrDefault(product.id(), 0));
  }
}
