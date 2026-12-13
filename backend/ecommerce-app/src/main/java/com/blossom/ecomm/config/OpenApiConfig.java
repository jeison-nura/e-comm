package com.blossom.ecomm.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  OpenAPI openApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("E-commerce API")
                .version("v1")
                .description(
                    """
                    Errors use RFC 9457 ProblemDetail (400, 401, 403, 404, 409, 500).
                    Public: registration, login, refresh, logout, catalog reads and availability.
                    ADMIN: product writes and /api/admin/**. CUSTOMER: /api/orders/**.
                    The refresh token travels only in the HttpOnly cookie `refresh_token`.
                    """))
        .components(
            new Components()
                .addSecuritySchemes(
                    "bearer",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
        .addSecurityItem(new SecurityRequirement().addList("bearer"));
  }
}
