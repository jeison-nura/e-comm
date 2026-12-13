package com.blossom.ecomm;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Real PostgreSQL through Testcontainers. Tests create their own data, so they can share it. */
@SpringBootTest(
    properties = {
      "app.jwt.secret=test-only-secret-test-only-secret-1234",
      "app.admin.email=admin@test.local",
      "app.admin.password=admin-password-1",
      "app.auth.rate-limit.attempts=10000",
      "spring.datasource.hikari.maximum-pool-size=20"
    })
@AutoConfigureMockMvc
@Import(IntegrationTestSupport.Database.class)
abstract class IntegrationTestSupport {

  @TestConfiguration(proxyBeanMethods = false)
  static class Database {
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
      return new PostgreSQLContainer("postgres:16-alpine");
    }
  }

  static final String PASSWORD = "customer-password-1";

  @Autowired MockMvc mvc;

  String adminToken() throws Exception {
    return login("admin@test.local", "admin-password-1");
  }

  String customerToken() throws Exception {
    String email = "c-" + UUID.randomUUID() + "@test.local";
    mvc.perform(
            json(
                post("/api/auth/register"),
                """
                {"name":"Customer","email":"%s","password":"%s"}
                """
                    .formatted(email, PASSWORD)))
        .andExpect(status().isCreated());
    return login(email, PASSWORD);
  }

  String login(String email, String password) throws Exception {
    String body =
        mvc.perform(
                json(
                    post("/api/auth/login"),
                    "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.accessToken");
  }

  UUID createProduct(String adminToken, String name, String category, String price)
      throws Exception {
    String body =
        mvc.perform(
                as(
                    adminToken,
                    json(
                        post("/api/products"),
                        """
                        {"name":"%s","description":"Desc","category":"%s","price":%s}
                        """
                            .formatted(name, category, price))))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return UUID.fromString(JsonPath.read(body, "$.id"));
  }

  UUID stockedProduct(String adminToken, int quantity) throws Exception {
    UUID id = createProduct(adminToken, "Item " + UUID.randomUUID(), "test", "10.50");
    restock(adminToken, id, quantity);
    return id;
  }

  void restock(String adminToken, UUID productId, int quantity) throws Exception {
    mvc.perform(
            as(
                adminToken,
                json(
                    post("/api/admin/inventory/{id}/restock", productId),
                    "{\"quantity\":%d}".formatted(quantity))))
        .andExpect(status().isOk());
  }

  MockHttpServletRequestBuilder order(String token, UUID key, String items) {
    return as(token, json(post("/api/orders"), "{\"items\":[" + items + "]}"))
        .header("Idempotency-Key", key.toString());
  }

  static String line(UUID productId, int quantity) {
    return "{\"productId\":\"%s\",\"quantity\":%d}".formatted(productId, quantity);
  }

  static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, String body) {
    return builder.contentType(MediaType.APPLICATION_JSON).content(body);
  }

  static MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder builder) {
    return builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
  }
}
