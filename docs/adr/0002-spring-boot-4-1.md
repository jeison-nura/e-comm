# ADR 0002: Spring Boot 4.1.3 sobre Java 21

**Estado:** aceptada (2026-12-12).

## Contexto
El esqueleto inicial usaba Spring Boot 3.5.4, cuya línea ya no tiene soporte OSS.

## Decisión
Usar Spring Boot 4.1.3 (Spring Security 7, Hibernate 7, Flyway 12, Jackson 3, Testcontainers 2),
con springdoc 3.1, que es la línea correspondiente a Boot 4.1.

## Alternativas
4.2.0 (sin parches publicados todavía) y 3.5.x (sin parches de seguridad OSS).
