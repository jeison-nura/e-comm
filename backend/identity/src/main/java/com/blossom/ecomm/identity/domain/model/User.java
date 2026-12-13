package com.blossom.ecomm.identity.domain.model;

import com.blossom.ecomm.identity.domain.exception.InvalidUserDataException;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public record User(
    UUID id, String name, String email, String passwordHash, Role role, boolean active, Instant createdAt) {

  public User {
    Objects.requireNonNull(id);
    Objects.requireNonNull(role);
    Objects.requireNonNull(createdAt);
    if (name == null || name.isBlank()) {
      throw new InvalidUserDataException("Name is required");
    }
    if (passwordHash == null || passwordHash.isBlank()) {
      throw new InvalidUserDataException("Password hash is required");
    }
    name = name.strip();
    email = normalizeEmail(email);
  }

  public static User create(String name, String email, String passwordHash, Role role, Instant now) {
    return new User(UUID.randomUUID(), name, email, passwordHash, role, true, now);
  }

  public static String normalizeEmail(String email) {
    if (email == null || !email.contains("@")) {
      throw new InvalidUserDataException("A valid email is required");
    }
    return email.strip().toLowerCase(Locale.ROOT);
  }
}
