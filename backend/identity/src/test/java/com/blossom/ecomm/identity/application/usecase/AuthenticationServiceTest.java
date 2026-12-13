package com.blossom.ecomm.identity.application.usecase;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

  @Mock UserRepositoryPort users;
  @Mock RefreshSessionRepositoryPort sessions;
  @Mock PasswordHasherPort passwords;
  @Mock TokenPort tokens;

  private final Instant now = Instant.parse("2026-01-01T00:00:00Z");

  private AuthenticationService service() {
    lenient().when(passwords.hash(any())).thenReturn("hash");
    lenient().when(tokens.hashRefreshToken("raw")).thenReturn("hashed");
    IdentityTransactionPort direct =
        new IdentityTransactionPort() {
          @Override
          public <T> T execute(Supplier<T> work) {
            return work.get();
          }
        };
    return new AuthenticationService(
        users,
        sessions,
        passwords,
        tokens,
        direct,
        Clock.fixed(now, java.time.ZoneOffset.UTC),
        Duration.ofMinutes(15),
        Duration.ofDays(7));
  }

  private RefreshSession session(Instant expiresAt, Instant revokedAt) {
    return new RefreshSession(
        UUID.randomUUID(),
        UUID.randomUUID(),
        UUID.randomUUID(),
        "hashed",
        expiresAt,
        revokedAt,
        null,
        now.minusSeconds(60));
  }

  @Test
  void expiredSessionsAreRejected() {
    when(sessions.findByTokenHash("hashed")).thenReturn(Optional.of(session(now, null)));

    assertThatThrownBy(() -> service().refresh("raw"))
        .isInstanceOf(AuthenticationFailedException.class);
    verify(sessions, never()).insert(any());
  }

  @Test
  void reusingARevokedTokenRevokesItsFamily() {
    RefreshSession revoked = session(now.plusSeconds(60), now.minusSeconds(1));
    when(sessions.findByTokenHash("hashed")).thenReturn(Optional.of(revoked));

    assertThatThrownBy(() -> service().refresh("raw"))
        .isInstanceOf(AuthenticationFailedException.class);
    verify(sessions).revokeFamily(eq(revoked.familyId()), any());
  }

  @Test
  void losingARotationRaceRevokesTheFamily() {
    RefreshSession active = session(now.plusSeconds(60), null);
    User user =
        new User(active.userId(), "A", "a@b.co", "hash", Role.CUSTOMER, true, now);
    when(sessions.findByTokenHash("hashed")).thenReturn(Optional.of(active));
    when(users.findById(active.userId())).thenReturn(Optional.of(user));
    when(tokens.newRefreshToken()).thenReturn("next");
    when(tokens.hashRefreshToken("next")).thenReturn("next-hash");
    when(sessions.revokeIfActive(eq(active.id()), any(), any())).thenReturn(false);

    assertThatThrownBy(() -> service().refresh("raw"))
        .isInstanceOf(AuthenticationFailedException.class);
    verify(sessions).revokeFamily(eq(active.familyId()), any());
  }

  @Test
  void unknownUsersAndShortPasswordsAreRejected() {
    when(users.findByEmail("a@b.co")).thenReturn(Optional.empty());
    when(passwords.matches("whatever1", "hash")).thenReturn(false);

    assertThatThrownBy(() -> service().login("a@b.co", "whatever1"))
        .isInstanceOf(AuthenticationFailedException.class);
    assertThatThrownBy(() -> service().register("A", "a@b.co", "short"))
        .isInstanceOf(InvalidUserDataException.class);
    assertThatThrownBy(() -> service().register("A", "a@b.co", "ñ".repeat(40)))
        .isInstanceOf(InvalidUserDataException.class);
  }

  private User user(boolean active) {
    return new User(UUID.randomUUID(), "A", "a@b.co", "hash", Role.CUSTOMER, active, now);
  }

  @Test
  void wrongPasswordsInactiveUsersAndOversizedInputCannotLogIn() {
    when(users.findByEmail("a@b.co")).thenReturn(Optional.of(user(false)));
    lenient().when(passwords.matches("right-password", "hash")).thenReturn(true);

    for (String password : new String[] {null, "x".repeat(73), "wrong-password", "right-password"}) {
      assertThatThrownBy(() -> service().login("a@b.co", password))
          .isInstanceOf(AuthenticationFailedException.class);
    }
    verify(sessions, never()).insert(any());
  }

  @Test
  void blankUnknownAndOrphanRefreshTokensAreRejected() {
    for (String token : new String[] {null, " "}) {
      assertThatThrownBy(() -> service().refresh(token))
          .isInstanceOf(AuthenticationFailedException.class);
    }
    when(sessions.findByTokenHash("hashed"))
        .thenReturn(Optional.empty())
        .thenReturn(Optional.of(session(now.plusSeconds(60), null)));
    when(users.findById(any())).thenReturn(Optional.of(user(false)));

    assertThatThrownBy(() -> service().refresh("raw"))
        .isInstanceOf(AuthenticationFailedException.class);
    assertThatThrownBy(() -> service().refresh("raw"))
        .isInstanceOf(AuthenticationFailedException.class);
    verify(sessions, never()).insert(any());
  }

  @Test
  void logoutRevokesTheFamilyOnlyForARealToken() {
    RefreshSession active = session(now.plusSeconds(60), null);
    when(sessions.findByTokenHash("hashed")).thenReturn(Optional.of(active));

    service().logout(null);
    service().logout(" ");
    verify(sessions, never()).revokeFamily(any(), any());
    service().logout("raw");

    verify(sessions).revokeFamily(eq(active.familyId()), any());
  }

  @Test
  void theAdminIsCreatedOnlyWhenTheEmailIsFree() {
    when(users.findByEmail("a@b.co"))
        .thenReturn(Optional.of(user(true)))
        .thenReturn(Optional.empty());
    when(users.insert(any())).thenAnswer(i -> i.getArgument(0));

    service().provisionAdmin("Admin", "a@b.co", "admin-password");
    verify(users, never()).insert(any());
    service().provisionAdmin("Admin", "a@b.co", "admin-password");

    verify(users).insert(argThat(u -> u.role() == Role.ADMIN));
    assertThatThrownBy(() -> service().register("A", "a@b.co", null))
        .isInstanceOf(InvalidUserDataException.class);
  }
}
