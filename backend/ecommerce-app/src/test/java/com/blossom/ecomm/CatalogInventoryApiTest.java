package com.blossom.ecomm;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class CatalogInventoryApiTest extends IntegrationTestSupport {

  private static final String PRODUCT =
      "{\"name\":\"N\",\"description\":\"D\",\"category\":\"c\",\"price\":1}";

  @Test
  void onlyAdminsManageProductsAndInventory() throws Exception {
    String customer = customerToken();
    UUID id = UUID.randomUUID();

    mvc.perform(json(post("/api/products"), PRODUCT)).andExpect(status().isUnauthorized());
    mvc.perform(as(customer, json(post("/api/products"), PRODUCT)))
        .andExpect(status().isForbidden());
    mvc.perform(as(customer, delete("/api/products/{id}", id))).andExpect(status().isForbidden());
    mvc.perform(as(customer, get("/api/admin/inventory"))).andExpect(status().isForbidden());
    mvc.perform(
            as(
                customer,
                json(post("/api/admin/inventory/{id}/restock", id), "{\"quantity\":1}")))
        .andExpect(status().isForbidden());
    mvc.perform(as(adminToken(), get("/api/orders/me"))).andExpect(status().isForbidden());
  }

  @Test
  void filtersByNameCategoryAndPriceRange() throws Exception {
    String admin = adminToken();
    String category = "cat-" + UUID.randomUUID();
    createProduct(admin, "Red 100% Mug", category, "8.00");
    createProduct(admin, "Blue Mug", category, "20.00");

    mvc.perform(get("/api/products").param("category", category))
        .andExpect(jsonPath("$.totalElements").value(2));
    mvc.perform(get("/api/products").param("category", category).param("name", "100%"))
        .andExpect(jsonPath("$.totalElements").value(1));
    mvc.perform(
            get("/api/products")
                .param("category", category)
                .param("minPrice", "10")
                .param("maxPrice", "30"))
        .andExpect(jsonPath("$.content[0].name").value("Blue Mug"));
    mvc.perform(get("/api/products").param("category", category).param("sort", "price,desc"))
        .andExpect(jsonPath("$.content[0].price").value(20.0));
    mvc.perform(get("/api/products").param("sort", "password")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/products").param("size", "1000")).andExpect(status().isBadRequest());
  }

  @Test
  void updatesWithOptimisticVersionAndDeactivatesLogically() throws Exception {
    String admin = adminToken();
    UUID id = createProduct(admin, "Lamp", "home", "30.00");
    String update =
        "{\"name\":\"Lamp 2\",\"description\":\"D\",\"category\":\"home\",\"price\":31,"
            + "\"active\":true,\"version\":0}";

    mvc.perform(as(admin, json(put("/api/products/{id}", id), update)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.version").value(1));
    mvc.perform(as(admin, json(put("/api/products/{id}", id), update)))
        .andExpect(status().isConflict());

    mvc.perform(as(admin, delete("/api/products/{id}", id))).andExpect(status().isNoContent());
    mvc.perform(get("/api/products/{id}", id)).andExpect(status().isNotFound());
    mvc.perform(as(admin, get("/api/admin/products/{id}", id)))
        .andExpect(jsonPath("$.active").value(false));
    mvc.perform(as(admin, get("/api/admin/products").param("name", "Lamp 2")))
        .andExpect(jsonPath("$.content[?(@.id == '" + id + "')].active").value(false));
    mvc.perform(get("/api/admin/products")).andExpect(status().isUnauthorized());
    mvc.perform(as(customerToken(), get("/api/admin/products"))).andExpect(status().isForbidden());
  }

  @Test
  void stockStartsAtZeroAndOnlyRestockMakesItAvailable() throws Exception {
    String admin = adminToken();
    UUID id = createProduct(admin, "Chair", "home", "45.00");

    mvc.perform(get("/api/inventory/availability").param("productIds", id.toString()))
        .andExpect(jsonPath("$[0].available").value(false))
        .andExpect(jsonPath("$[0].quantity").value(0));

    restock(admin, id, 3);
    restock(admin, id, 2);

    mvc.perform(as(admin, get("/api/admin/inventory/{id}", id)))
        .andExpect(jsonPath("$.availableQuantity").value(5));
    mvc.perform(as(admin, get("/api/admin/inventory/{id}/movements", id)))
        .andExpect(jsonPath("$.length()").value(2));
    mvc.perform(as(admin, get("/api/admin/inventory")))
        .andExpect(jsonPath("$.content").isArray());
    mvc.perform(get("/api/inventory/availability").param("productIds", id.toString()))
        .andExpect(jsonPath("$[0].available").value(true));
  }

  @Test
  void restockValidatesQuantityAndProduct() throws Exception {
    String admin = adminToken();
    mvc.perform(
            as(
                admin,
                json(
                    post("/api/admin/inventory/{id}/restock", UUID.randomUUID()),
                    "{\"quantity\":1}")))
        .andExpect(status().isNotFound());
    mvc.perform(
            as(
                admin,
                json(
                    post("/api/admin/inventory/{id}/restock", UUID.randomUUID()),
                    "{\"quantity\":0}")))
        .andExpect(status().isBadRequest());
  }
}
