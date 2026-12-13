package com.blossom.ecomm.identity.infrastructure.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface RefreshSessionJpaRepository extends JpaRepository<RefreshSessionJpaEntity, UUID> {

  @Modifying
  @Query("delete from RefreshSessionJpaEntity s where s.expiresAt < :now")
  int deleteExpired(Instant now);

  Optional<RefreshSessionJpaEntity> findByTokenHash(String tokenHash);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
      update RefreshSessionJpaEntity s
         set s.revokedAt = :now, s.replacedBySessionId = :replacedBy
       where s.id = :id and s.revokedAt is null
      """)
  int revokeIfActive(UUID id, UUID replacedBy, Instant now);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
      update RefreshSessionJpaEntity s set s.revokedAt = :now
       where s.familyId = :familyId and s.revokedAt is null
      """)
  int revokeFamily(UUID familyId, Instant now);
}
