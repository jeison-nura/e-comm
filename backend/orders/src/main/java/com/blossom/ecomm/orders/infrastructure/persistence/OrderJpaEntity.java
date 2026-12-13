package com.blossom.ecomm.orders.infrastructure.persistence;

import com.blossom.ecomm.orders.domain.model.Order;
import com.blossom.ecomm.orders.domain.model.OrderStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(schema = "orders", name = "orders")
public class OrderJpaEntity extends OrdersBaseJpaEntity {

  @Column(name = "user_id")
  private UUID userId;

  private BigDecimal total;

  @Enumerated(EnumType.STRING)
  private OrderStatus status;

  @OneToMany(cascade = CascadeType.ALL)
  @JoinColumn(name = "order_id", nullable = false, updatable = false)
  @OrderBy("productName")
  @BatchSize(size = 50)
  private List<OrderItemJpaEntity> items = new ArrayList<>();

  protected OrderJpaEntity() {}

  static OrderJpaEntity from(Order order) {
    OrderJpaEntity entity = new OrderJpaEntity();
    entity.id = order.id();
    entity.createdAt = order.createdAt();
    entity.updatedAt = order.createdAt();
    entity.userId = order.userId();
    entity.total = order.total();
    entity.status = order.status();
    order.items().forEach(i -> entity.items.add(OrderItemJpaEntity.from(i)));
    return entity;
  }

  Order toDomain() {
    return new Order(
        id,
        userId,
        items.stream().map(OrderItemJpaEntity::toDomain).toList(),
        total,
        status,
        createdAt);
  }
}
