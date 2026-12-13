package com.blossom.ecomm.inventory.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

public interface InventoryItemJpaRepository extends JpaRepository<InventoryItemJpaEntity, UUID> {

  List<InventoryItemJpaEntity> findByProductIdIn(List<UUID> productIds);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @NativeQuery(
      """
      UPDATE inventory.inventory_items
         SET available_quantity = available_quantity - :quantity,
             version = version + 1,
             updated_at = CURRENT_TIMESTAMP
       WHERE product_id = :productId
         AND available_quantity >= :quantity
      """)
  int deduct(UUID productId, int quantity);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @NativeQuery(
      """
      INSERT INTO inventory.inventory_items AS item
             (id, product_id, available_quantity, version, updated_at)
      VALUES (:id, :productId, :quantity, 0, CURRENT_TIMESTAMP)
      ON CONFLICT (product_id) DO UPDATE
         SET available_quantity = item.available_quantity + excluded.available_quantity,
             version = item.version + 1,
             updated_at = CURRENT_TIMESTAMP
      """)
  int increase(UUID id, UUID productId, int quantity);
}
