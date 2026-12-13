package com.blossom.ecomm.inventory.infrastructure.persistence;

import com.blossom.ecomm.inventory.domain.model.MovementType;
import com.blossom.ecomm.inventory.domain.model.StockMovement;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "inventory", name = "stock_movements")
public class StockMovementJpaEntity {

  @Id private UUID id;

  @Column(name = "product_id")
  private UUID productId;

  @Column(name = "quantity_delta")
  private int quantityDelta;

  @Enumerated(EnumType.STRING)
  @Column(name = "movement_type")
  private MovementType type;

  @Column(name = "reference_id")
  private UUID referenceId;

  @Column(name = "created_by")
  private UUID createdBy;

  private String note;

  @Column(name = "created_at")
  private Instant createdAt;

  protected StockMovementJpaEntity() {}

  static StockMovementJpaEntity from(StockMovement movement) {
    StockMovementJpaEntity entity = new StockMovementJpaEntity();
    entity.id = movement.id();
    entity.productId = movement.productId();
    entity.quantityDelta = movement.quantityDelta();
    entity.type = movement.type();
    entity.referenceId = movement.referenceId();
    entity.createdBy = movement.createdBy();
    entity.note = movement.note();
    entity.createdAt = movement.createdAt();
    return entity;
  }

  StockMovement toDomain() {
    return new StockMovement(
        id, productId, quantityDelta, type, referenceId, createdBy, note, createdAt);
  }
}
