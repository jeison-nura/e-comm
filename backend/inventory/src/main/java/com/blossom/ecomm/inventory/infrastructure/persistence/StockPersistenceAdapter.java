package com.blossom.ecomm.inventory.infrastructure.persistence;

import com.blossom.ecomm.inventory.application.port.out.StockRepositoryPort;
import com.blossom.ecomm.inventory.domain.model.StockMovement;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

@Repository
public class StockPersistenceAdapter implements StockRepositoryPort {

  private final InventoryItemJpaRepository items;
  private final StockMovementJpaRepository movements;

  public StockPersistenceAdapter(
      InventoryItemJpaRepository items, StockMovementJpaRepository movements) {
    this.items = items;
    this.movements = movements;
  }

  @Override
  public boolean tryDeduct(UUID productId, int quantity) {
    return items.deduct(productId, quantity) == 1;
  }

  @Override
  public void increase(UUID productId, int quantity) {
    items.increase(UUID.randomUUID(), productId, quantity);
  }

  @Override
  public Map<UUID, Integer> findQuantities(List<UUID> productIds) {
    return items.findByProductIdIn(productIds).stream()
        .collect(
            Collectors.toMap(
                InventoryItemJpaEntity::productId, InventoryItemJpaEntity::availableQuantity));
  }

  @Override
  public void recordMovement(StockMovement movement) {
    movements.save(StockMovementJpaEntity.from(movement));
  }

  @Override
  public List<StockMovement> findRecentMovements(UUID productId, int limit) {
    return movements.findByProductIdOrderByCreatedAtDesc(productId, Limit.of(limit)).stream()
        .map(StockMovementJpaEntity::toDomain)
        .toList();
  }
}
