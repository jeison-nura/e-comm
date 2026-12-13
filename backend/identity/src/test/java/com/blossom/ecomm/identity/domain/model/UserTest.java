package com.blossom.ecomm.identity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blossom.ecomm.identity.domain.exception.InvalidUserDataException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class UserTest {

  private static User create(String name, String email, String hash) {
    return User.create(name, email, hash, Role.CUSTOMER, Instant.EPOCH);
  }

  @Test
  void normalizesNameAndEmail() {
    User user = create("  Ana ", " ANA@Test.Local ", "hash");

    assertThat(user.name()).isEqualTo("Ana");
    assertThat(user.email()).isEqualTo("ana@test.local");
  }

  @Test
  void rejectsMissingData() {
    for (String[] bad :
        new String[][] {
          {null, "a@b.co", "hash"},
          {" ", "a@b.co", "hash"},
          {"Ana", null, "hash"},
          {"Ana", "no-at-sign", "hash"},
          {"Ana", "a@b.co", null},
          {"Ana", "a@b.co", " "}
        }) {
      assertThatThrownBy(() -> create(bad[0], bad[1], bad[2]))
          .isInstanceOf(InvalidUserDataException.class);
    }
  }
}
