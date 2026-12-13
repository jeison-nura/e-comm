package com.blossom.ecomm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.blossom.ecomm.identity.infrastructure.persistence.RefreshSessionPersistenceAdapter;
import com.blossom.ecomm.orders.infrastructure.persistence.IdempotencyPersistenceAdapter;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.auth.rate-limit.attempts=3")
class RateLimitAndPurgeTest extends IntegrationTestSupport {

  @Autowired JdbcTemplate jdbc;
  @Autowired RefreshSessionPersistenceAdapter sessions;
  @Autowired IdempotencyPersistenceAdapter idempotency;

  @Test
  void loginIsLimitedPerClientAddress() throws Exception {
    String body = "{\"email\":\"nobody@test.local\",\"password\":\"wrong-password\"}";
    for (int i = 0; i < 3; i++) {
      mvc.perform(json(post("/api/auth/login"), body).with(from("203.0.113.7")))
          .andExpect(status().isUnauthorized());
    }

    mvc.perform(json(post("/api/auth/login"), body).with(from("203.0.113.7")))
        .andExpect(status().isTooManyRequests())
        .andExpect(header().exists("Retry-After"));
    mvc.perform(json(post("/api/auth/login"), body).with(from("203.0.113.8")))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void purgeRemovesOnlyExpiredSessionsAndOldIdempotencyRecords() throws Exception {
    String customer = customerToken();
    UUID product = stockedProduct(adminToken(), 2);
    UUID oldKey = UUID.randomUUID();
    UUID freshKey = UUID.randomUUID();
    mvc.perform(order(customer, oldKey, line(product, 1))).andExpect(status().isCreated());
    mvc.perform(order(customer, freshKey, line(product, 1))).andExpect(status().isCreated());
    jdbc.update(
        "UPDATE orders.idempotency_records SET created_at = now() - interval '31 days'"
            + " WHERE idempotency_key = ?",
        oldKey);
    int live = count("identity.refresh_sessions");
    jdbc.update(
        "UPDATE identity.refresh_sessions SET expires_at = now() - interval '1 minute'"
            + " WHERE id = (SELECT id FROM identity.refresh_sessions LIMIT 1)");

    sessions.purgeExpired();
    idempotency.purgeExpired();

    assertThat(count("identity.refresh_sessions")).isEqualTo(live - 1);
    assertThat(
            jdbc.queryForList(
                "SELECT idempotency_key FROM orders.idempotency_records"
                    + " WHERE idempotency_key IN (?, ?)",
                UUID.class,
                oldKey,
                freshKey))
        .containsExactly(freshKey);
  }

  private int count(String table) {
    return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
  }

  private static org.springframework.test.web.servlet.request.RequestPostProcessor from(String ip) {
    return request -> {
      request.setRemoteAddr(ip);
      return request;
    };
  }
}
