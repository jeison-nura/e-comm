package com.blossom.ecomm.orders.infrastructure.persistence;

import com.blossom.ecomm.orders.domain.model.OrderItem;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(schema = "orders", name = "order_items")
public class OrderItemJpaEntity {

  @Id private UUID id;

  @Column(name = "product_id")
  private UUID productId;

  @Column(name = "product_name")
  private String productName;

  private int quantity;

  @Column(name = "unit_price")
  private BigDecimal unitPrice;

  protected OrderItemJpaEntity() {}

  static OrderItemJpaEntity from(OrderItem item) {
    OrderItemJpaEntity entity = new OrderItemJpaEntity();
    entity.id = item.id();
    entity.productId = item.productId();
    entity.productName = item.productNameSnapshot();
    entity.quantity = item.quantity();
    entity.unitPrice = item.unitPrice();
    return entity;
  }

  OrderItem toDomain() {
    return new OrderItem(id, productId, productName, quantity, unitPrice);
  }
}
