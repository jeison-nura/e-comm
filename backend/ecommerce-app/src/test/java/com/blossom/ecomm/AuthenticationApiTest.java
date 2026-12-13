package com.blossom.ecomm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class AuthenticationApiTest extends IntegrationTestSupport {

  @Test
  void publicRegistrationAlwaysCreatesACustomerAndNeverExposesTheHash() throws Exception {
    String email = "r-" + UUID.randomUUID() + "@test.local";
    String body =
        "{\"name\":\"A\",\"email\":\"%s\",\"password\":\"%s\",\"role\":\"ADMIN\"}"
            .formatted(email, PASSWORD);

    mvc.perform(json(post("/api/auth/register"), body))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.role").value("CUSTOMER"))
        .andExpect(jsonPath("$.passwordHash").doesNotExist());

    mvc.perform(json(post("/api/auth/register"), body.replace(email, email.toUpperCase())))
        .andExpect(status().isConflict());
  }

  @Test
  void rejectsInvalidInputAndBadCredentials() throws Exception {
    mvc.perform(
            json(
                post("/api/auth/register"),
                "{\"name\":\"\",\"email\":\"nope\",\"password\":\"short\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.email").exists());

    mvc.perform(
            json(
                post("/api/auth/login"),
                "{\"email\":\"admin@test.local\",\"password\":\"wrong-password\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void refreshRotatesAndReusingAnOldTokenRevokesTheWholeFamily() throws Exception {
    Cookie first = loginCookie();
    assertThat(first.isHttpOnly()).isTrue();
    assertThat(first.getSecure()).isTrue();
    assertThat(first.getPath()).isEqualTo("/api/auth");

    Cookie second =
        mvc.perform(post("/api/auth/refresh").cookie(first))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn()
            .getResponse()
            .getCookie("refresh_token");
    assertThat(second.getValue()).isNotEqualTo(first.getValue());

    mvc.perform(post("/api/auth/refresh").cookie(first)).andExpect(status().isUnauthorized());
    mvc.perform(post("/api/auth/refresh").cookie(second)).andExpect(status().isUnauthorized());
  }

  @Test
  void logoutRevokesTheSession() throws Exception {
    Cookie session = loginCookie();

    mvc.perform(post("/api/auth/logout").cookie(session))
        .andExpect(status().isNoContent())
        .andExpect(cookie().maxAge("refresh_token", 0));

    mvc.perform(post("/api/auth/refresh").cookie(session)).andExpect(status().isUnauthorized());
    mvc.perform(post("/api/auth/refresh")).andExpect(status().isUnauthorized());
  }

  @Test
  void rejectsForgedTokensAndForeignOrigins() throws Exception {
    mvc.perform(as("not-a-jwt", get("/api/orders/me"))).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/orders/me")).andExpect(status().isUnauthorized());

    mvc.perform(
            post("/api/auth/refresh")
                .cookie(loginCookie())
                .header(HttpHeaders.ORIGIN, "https://evil.example"))
        .andExpect(status().isForbidden());
  }

  private Cookie loginCookie() throws Exception {
    return mvc.perform(
            json(
                post("/api/auth/login"),
                "{\"email\":\"admin@test.local\",\"password\":\"admin-password-1\"}"))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getCookie("refresh_token");
  }
}
