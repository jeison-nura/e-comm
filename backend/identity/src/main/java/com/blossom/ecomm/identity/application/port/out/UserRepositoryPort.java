package com.blossom.ecomm.identity.application.port.out;

import com.blossom.ecomm.identity.domain.model.User;
import java.util.Optional;
import java.util.UUID;

public interface UserRepositoryPort {
  Optional<User> findByEmail(String email);

  Optional<User> findById(UUID id);

  /** @throws com.blossom.ecomm.identity.domain.exception.EmailAlreadyUsedException on duplicates */
  User insert(User user);
}
