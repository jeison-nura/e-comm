package com.blossom.ecomm.identity.infrastructure.persistence;

import com.blossom.ecomm.identity.domain.model.Role;
import com.blossom.ecomm.identity.domain.model.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(schema = "identity", name = "users")
public class UserJpaEntity extends IdentityBaseJpaEntity {

  private String name;
  private String email;

  @Column(name = "password_hash")
  private String passwordHash;

  @Enumerated(EnumType.STRING)
  private Role role;

  private boolean active;

  protected UserJpaEntity() {}

  static UserJpaEntity from(User user) {
    UserJpaEntity entity = new UserJpaEntity();
    entity.id = user.id();
    entity.createdAt = user.createdAt();
    entity.updatedAt = user.createdAt();
    entity.name = user.name();
    entity.email = user.email();
    entity.passwordHash = user.passwordHash();
    entity.role = user.role();
    entity.active = user.active();
    return entity;
  }

  User toDomain() {
    return new User(id, name, email, passwordHash, role, active, createdAt);
  }
}
