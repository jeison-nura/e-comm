package com.blossom.ecomm.inventory.application.port.out;

import com.blossom.ecomm.inventory.domain.model.StockMovement;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface StockRepositoryPort {

  /** Atomic conditional decrement. False if there is not enough stock. */
  boolean tryDeduct(UUID productId, int quantity);

  /** Atomic increment, creating the inventory item on first restock. */
  void increase(UUID productId, int quantity);

  /** Products without an inventory item are absent from the map. */
  Map<UUID, Integer> findQuantities(List<UUID> productIds);

  void recordMovement(StockMovement movement);

  List<StockMovement> findRecentMovements(UUID productId, int limit);
}
