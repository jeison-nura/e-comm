package com.blossom.ecomm.config;

import java.util.List;
import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Each module owns its schema, its migrations and its own migration history. */
@Configuration
public class ModuleMigrationsConfig {

  private static final List<String> MODULES = List.of("identity", "catalog", "inventory", "orders");

  @Bean
  FlywayMigrationStrategy perModuleMigrations() {
    return flyway ->
        MODULES.forEach(
            module ->
                Flyway.configure()
                    .configuration(flyway.getConfiguration())
                    .schemas(module)
                    .defaultSchema(module)
                    .locations("classpath:db/migration/" + module)
                    .load()
                    .migrate());
  }
}
