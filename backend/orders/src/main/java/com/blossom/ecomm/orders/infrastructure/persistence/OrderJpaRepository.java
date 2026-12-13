package com.blossom.ecomm.orders.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderJpaRepository extends JpaRepository<OrderJpaEntity, UUID> {

  Optional<OrderJpaEntity> findByIdAndUserId(UUID id, UUID userId);

  Page<OrderJpaEntity> findByUserId(UUID userId, Pageable pageable);
}
