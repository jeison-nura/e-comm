package com.blossom.ecomm.identity.infrastructure.persistence;

import com.blossom.ecomm.identity.application.port.out.UserRepositoryPort;
import com.blossom.ecomm.identity.domain.exception.EmailAlreadyUsedException;
import com.blossom.ecomm.identity.domain.model.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class UserPersistenceAdapter implements UserRepositoryPort {

  private final UserJpaRepository repository;

  public UserPersistenceAdapter(UserJpaRepository repository) {
    this.repository = repository;
  }

  @Override
  public Optional<User> findByEmail(String email) {
    return repository.findByEmail(email).map(UserJpaEntity::toDomain);
  }

  @Override
  public Optional<User> findById(UUID id) {
    return repository.findById(id).map(UserJpaEntity::toDomain);
  }

  @Override
  public User insert(User user) {
    try {
      return repository.saveAndFlush(UserJpaEntity.from(user)).toDomain();
    } catch (DataIntegrityViolationException e) {
      // Only the unique email constraint can fail here: every other field is domain-validated.
      throw new EmailAlreadyUsedException();
    }
  }
}
