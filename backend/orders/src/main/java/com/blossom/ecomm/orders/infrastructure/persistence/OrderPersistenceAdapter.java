package com.blossom.ecomm.orders.infrastructure.persistence;

import com.blossom.ecomm.orders.application.dto.OrderPage;
import com.blossom.ecomm.orders.application.port.out.OrderRepositoryPort;
import com.blossom.ecomm.orders.domain.model.Order;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Reads are transactional so lazy items can be mapped before the session closes. */
@Repository
public class OrderPersistenceAdapter implements OrderRepositoryPort {

  private final OrderJpaRepository repository;

  public OrderPersistenceAdapter(OrderJpaRepository repository) {
    this.repository = repository;
  }

  @Override
  public Order save(Order order) {
    return repository.saveAndFlush(OrderJpaEntity.from(order)).toDomain();
  }

  @Override
  @Transactional(readOnly = true)
  public Optional<Order> findByIdAndUserId(UUID orderId, UUID userId) {
    return repository.findByIdAndUserId(orderId, userId).map(OrderJpaEntity::toDomain);
  }

  @Override
  @Transactional(readOnly = true)
  public OrderPage<Order> findByUserId(UUID userId, int page, int size) {
    Sort newestFirst = Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"));
    Page<OrderJpaEntity> found =
        repository.findByUserId(userId, PageRequest.of(page, size, newestFirst));
    return new OrderPage<>(
        found.getContent().stream().map(OrderJpaEntity::toDomain).toList(),
        found.getNumber(),
        found.getSize(),
        found.getTotalElements(),
        found.getTotalPages());
  }
}
