package com.blossom.ecomm;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderApiTest extends IntegrationTestSupport {

  @Test
  void createsAnOrderWithServerTotalsDeductsStockAndKeepsItPrivate() throws Exception {
    String admin = adminToken();
    String customer = customerToken();
    UUID a = stockedProduct(admin, 5);
    UUID b = stockedProduct(admin, 5);

    String body =
        mvc.perform(order(customer, UUID.randomUUID(), line(a, 2) + "," + line(b, 1)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("CREATED"))
            .andExpect(jsonPath("$.total").value(31.50))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String orderId = JsonPath.read(body, "$.id");

    assertStock(admin, a, 3);
    assertStock(admin, b, 4);
    mvc.perform(as(customer, get("/api/orders/me")))
        .andExpect(jsonPath("$.totalElements").value(1))
        .andExpect(jsonPath("$.content[0].items.length()").value(2));
    mvc.perform(as(customer, get("/api/orders/{id}", orderId))).andExpect(status().isOk());
    mvc.perform(as(customerToken(), get("/api/orders/{id}", orderId)))
        .andExpect(status().isNotFound());
  }

  @Test
  void sameKeyReturnsTheOriginalOrderAndADifferentPayloadConflicts() throws Exception {
    String admin = adminToken();
    String customer = customerToken();
    UUID a = stockedProduct(admin, 5);
    UUID key = UUID.randomUUID();

    String first =
        mvc.perform(order(customer, key, line(a, 2)))
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    String orderId = JsonPath.read(first, "$.id");

    mvc.perform(order(customer, key, line(a, 2)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(orderId));
    mvc.perform(order(customer, key, line(a, 3)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    assertStock(admin, a, 3);
  }

  @Test
  void insufficientStockRollsEverythingBackAndTheKeyStaysUsable() throws Exception {
    String admin = adminToken();
    String customer = customerToken();
    UUID plenty = stockedProduct(admin, 5);
    UUID scarce = stockedProduct(admin, 1);
    UUID key = UUID.randomUUID();
    String items = line(plenty, 2) + "," + line(scarce, 2);

    mvc.perform(order(customer, key, items))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
        .andExpect(jsonPath("$.productId").value(scarce.toString()));

    assertStock(admin, plenty, 5);
    assertStock(admin, scarce, 1);
    mvc.perform(as(customer, get("/api/orders/me")))
        .andExpect(jsonPath("$.totalElements").value(0));

    restock(admin, scarce, 1);
    mvc.perform(order(customer, key, items)).andExpect(status().isCreated());
  }

  @Test
  void rejectsInactiveUnknownDuplicateAndMalformedRequests() throws Exception {
    String admin = adminToken();
    String customer = customerToken();
    UUID a = stockedProduct(admin, 5);

    mvc.perform(order(customer, UUID.randomUUID(), line(UUID.randomUUID(), 1)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value("PRODUCT_NOT_PURCHASABLE"));
    mvc.perform(order(customer, UUID.randomUUID(), line(a, 1) + "," + line(a, 1)))
        .andExpect(status().isBadRequest());
    mvc.perform(order(customer, UUID.randomUUID(), line(a, 0)))
        .andExpect(status().isBadRequest());
    mvc.perform(order(customer, UUID.randomUUID(), "")).andExpect(status().isBadRequest());
    mvc.perform(as(customer, json(post("/api/orders"), "{\"items\":[" + line(a, 1) + "]}")))
        .andExpect(status().isBadRequest());
    mvc.perform(order(admin, UUID.randomUUID(), line(a, 1))).andExpect(status().isForbidden());
    assertStock(admin, a, 5);
  }

  private void assertStock(String admin, UUID productId, int expected) throws Exception {
    mvc.perform(as(admin, get("/api/admin/inventory/{id}", productId)))
        .andExpect(jsonPath("$.availableQuantity").value(expected));
  }
}
