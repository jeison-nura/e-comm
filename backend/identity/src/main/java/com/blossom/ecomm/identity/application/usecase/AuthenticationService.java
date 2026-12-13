package com.blossom.ecomm.identity.application.usecase;

import com.blossom.ecomm.identity.application.dto.AuthResult;
import com.blossom.ecomm.identity.application.dto.UserView;
import com.blossom.ecomm.identity.application.port.in.AuthenticationUseCase;
import com.blossom.ecomm.identity.application.port.out.IdentityTransactionPort;
import com.blossom.ecomm.identity.application.port.out.PasswordHasherPort;
import com.blossom.ecomm.identity.application.port.out.RefreshSessionRepositoryPort;
import com.blossom.ecomm.identity.application.port.out.TokenPort;
import com.blossom.ecomm.identity.application.port.out.UserRepositoryPort;
import com.blossom.ecomm.identity.domain.exception.AuthenticationFailedException;
import com.blossom.ecomm.identity.domain.exception.InvalidUserDataException;
import com.blossom.ecomm.identity.domain.model.RefreshSession;
import com.blossom.ecomm.identity.domain.model.Role;
import com.blossom.ecomm.identity.domain.model.User;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public class AuthenticationService implements AuthenticationUseCase {

  private static final int MIN_PASSWORD_CHARS = 8;
  private static final int MAX_PASSWORD_BYTES = 72; // BCrypt limit

  private final UserRepositoryPort users;
  private final RefreshSessionRepositoryPort sessions;
  private final PasswordHasherPort passwords;
  private final TokenPort tokens;
  private final IdentityTransactionPort transaction;
  private final Clock clock;
  private final Duration accessTtl;
  private final Duration refreshTtl;
  private final String dummyHash;

  public AuthenticationService(
      UserRepositoryPort users,
      RefreshSessionRepositoryPort sessions,
      PasswordHasherPort passwords,
      TokenPort tokens,
      IdentityTransactionPort transaction,
      Clock clock,
      Duration accessTtl,
      Duration refreshTtl) {
    this.users = users;
    this.sessions = sessions;
    this.passwords = passwords;
    this.tokens = tokens;
    this.transaction = transaction;
    this.clock = clock;
    this.accessTtl = accessTtl;
    this.refreshTtl = refreshTtl;
    this.dummyHash = passwords.hash("timing-equalizer");
  }

  @Override
  public UserView register(String name, String email, String password) {
    return UserView.from(createUser(name, email, password, Role.CUSTOMER));
  }

  @Override
  public void provisionAdmin(String name, String email, String password) {
    if (users.findByEmail(User.normalizeEmail(email)).isEmpty()) {
      createUser(name, email, password, Role.ADMIN);
    }
  }

  private User createUser(String name, String email, String password, Role role) {
    requireValidPassword(password);
    String normalized = User.normalizeEmail(email);
    String hash = passwords.hash(password);
    // The adapter turns the unique-email violation into EmailAlreadyUsedException.
    return users.insert(User.create(name, normalized, hash, role, clock.instant()));
  }

  @Override
  public AuthResult login(String email, String password) {
    Optional<User> found = users.findByEmail(User.normalizeEmail(email));
    // Always run a hash comparison so response time does not reveal which emails exist.
    boolean matches =
        password != null
            && password.getBytes(StandardCharsets.UTF_8).length <= MAX_PASSWORD_BYTES
            && passwords.matches(password, found.map(User::passwordHash).orElse(dummyHash));
    if (!matches || found.isEmpty() || !found.get().active()) {
      throw new AuthenticationFailedException("Invalid email or password");
    }
    User user = found.get();
    return transaction.execute(() -> openSession(user, UUID.randomUUID(), UUID.randomUUID()));
  }

  @Override
  public AuthResult refresh(String refreshToken) {
    if (refreshToken == null || refreshToken.isBlank()) {
      throw invalidSession();
    }
    // The transaction must commit even on reuse, so that the family revocation is persisted;
    // the exception is therefore thrown after it.
    Optional<AuthResult> result = transaction.execute(() -> rotate(refreshToken));
    return result.orElseThrow(AuthenticationService::invalidSession);
  }

  private Optional<AuthResult> rotate(String refreshToken) {
    Instant now = clock.instant();
    Optional<RefreshSession> found =
        sessions.findByTokenHash(tokens.hashRefreshToken(refreshToken));
    if (found.isEmpty()) {
      return Optional.empty();
    }
    RefreshSession current = found.get();
    if (current.isRevoked()) {
      sessions.revokeFamily(current.familyId(), now);
      return Optional.empty();
    }
    Optional<User> user = users.findById(current.userId()).filter(User::active);
    if (current.isExpired(now) || user.isEmpty()) {
      return Optional.empty();
    }
    UUID nextId = UUID.randomUUID();
    AuthResult next = openSession(user.get(), nextId, current.familyId());
    if (!sessions.revokeIfActive(current.id(), nextId, now)) {
      sessions.revokeFamily(current.familyId(), now);
      return Optional.empty();
    }
    return Optional.of(next);
  }

  @Override
  public void logout(String refreshToken) {
    if (refreshToken == null || refreshToken.isBlank()) {
      return;
    }
    transaction.execute(
        () -> {
          sessions
              .findByTokenHash(tokens.hashRefreshToken(refreshToken))
              .ifPresent(s -> sessions.revokeFamily(s.familyId(), clock.instant()));
          return null;
        });
  }

  private AuthResult openSession(User user, UUID sessionId, UUID familyId) {
    Instant now = clock.instant();
    String refreshToken = tokens.newRefreshToken();
    sessions.insert(
        new RefreshSession(
            sessionId,
            user.id(),
            familyId,
            tokens.hashRefreshToken(refreshToken),
            now.plus(refreshTtl),
            null,
            null,
            now));
    return new AuthResult(
        tokens.issueAccessToken(user, accessTtl),
        accessTtl,
        refreshToken,
        refreshTtl,
        UserView.from(user));
  }

  private static void requireValidPassword(String password) {
    if (password == null
        || password.length() < MIN_PASSWORD_CHARS
        || password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
      throw new InvalidUserDataException("Password must be between 8 and 72 characters");
    }
  }

  private static AuthenticationFailedException invalidSession() {
    return new AuthenticationFailedException("Invalid or expired session");
  }
}
