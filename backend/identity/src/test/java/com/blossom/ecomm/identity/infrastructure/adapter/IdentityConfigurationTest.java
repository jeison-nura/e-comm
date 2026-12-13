package com.blossom.ecomm.identity.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.blossom.ecomm.identity.application.port.in.AuthenticationUseCase;
import org.junit.jupiter.api.Test;

class IdentityConfigurationTest {

  private final IdentityConfiguration configuration = new IdentityConfiguration();

  @Test
  void refusesAShortJwtSecret() {
    assertThatThrownBy(() -> configuration.tokenPort("too-short", "issuer"))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void createsTheAdminOnlyWithBothCredentials() throws Exception {
    AuthenticationUseCase authentication = mock(AuthenticationUseCase.class);

    configuration.adminProvisioner(authentication, "", "password-123", "Admin").run(null);
    configuration.adminProvisioner(authentication, "a@b.co", " ", "Admin").run(null);
    verifyNoInteractions(authentication);

    configuration.adminProvisioner(authentication, "a@b.co", "password-123", "Admin").run(null);
    verify(authentication).provisionAdmin("Admin", "a@b.co", "password-123");
  }
}
