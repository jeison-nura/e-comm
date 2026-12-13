package com.blossom.ecomm.config;

import com.blossom.ecomm.catalog.application.port.in.ProductManagementUseCase;
import com.blossom.ecomm.catalog.application.port.in.ProductQueryUseCase;
import com.blossom.ecomm.inventory.application.port.in.ManageInventoryUseCase;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Loads demo products and their stock into an empty catalog, through the modules' use cases. */
// Known limit: not atomic across products; empty the database if the first load is interrupted.
@Component
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

  /** Stock movements need an author; no user made these. */
  private static final UUID SYSTEM = new UUID(0, 0);

  private final ProductQueryUseCase products;
  private final ProductManagementUseCase catalog;
  private final ManageInventoryUseCase inventory;

  public DemoDataSeeder(
      ProductQueryUseCase products,
      ProductManagementUseCase catalog,
      ManageInventoryUseCase inventory) {
    this.products = products;
    this.catalog = catalog;
    this.inventory = inventory;
  }

  @Override
  public void run(ApplicationArguments args) throws IOException {
    if (products.listProducts(0, 1).totalElements() > 0) {
      return;
    }
    new ClassPathResource("demo/products.txt")
        .getContentAsString(StandardCharsets.UTF_8)
        .lines()
        .forEach(this::load);
  }

  /** Line format: name|category|price|stock|description */
  private void load(String line) {
    String[] field = line.split("\\|");
    UUID id = catalog.create(field[0], field[4], field[1], new BigDecimal(field[2])).id();
    int stock = Integer.parseInt(field[3]);
    if (stock > 0) {
      inventory.restock(id, stock, "Datos de demostración", SYSTEM);
    }
  }
}
