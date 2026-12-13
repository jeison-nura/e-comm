package com.blossom.ecomm.inventory.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Read model of a stock row. Writes go through atomic SQL, never through entity state. */
@Entity
@Table(schema = "inventory", name = "inventory_items")
public class InventoryItemJpaEntity {

  @Id private UUID id;

  @Column(name = "product_id")
  private UUID productId;

  @Column(name = "available_quantity")
  private int availableQuantity;

  private long version;

  @Column(name = "updated_at")
  private Instant updatedAt;

  protected InventoryItemJpaEntity() {}

  UUID productId() {
    return productId;
  }

  int availableQuantity() {
    return availableQuantity;
  }
}
