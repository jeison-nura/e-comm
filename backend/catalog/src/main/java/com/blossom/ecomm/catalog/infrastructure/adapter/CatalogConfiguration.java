package com.blossom.ecomm.catalog.infrastructure.adapter;

import com.blossom.ecomm.catalog.application.port.out.ProductRepositoryPort;
import com.blossom.ecomm.catalog.application.usecase.ProductService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CatalogConfiguration {

  /** Exposed once; it satisfies both ProductManagementUseCase and ProductQueryUseCase. */
  @Bean
  ProductService productService(ProductRepositoryPort products) {
    return new ProductService(products, Clock.systemUTC());
  }
}
