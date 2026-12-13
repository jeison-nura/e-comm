package com.blossom.ecomm.inventory.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementJpaRepository extends JpaRepository<StockMovementJpaEntity, UUID> {

  List<StockMovementJpaEntity> findByProductIdOrderByCreatedAtDesc(UUID productId, Limit limit);
}
