package com.blossom.ecomm.catalog.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Public contract: what other bounded contexts may know about a product. */
public record ProductSnapshot(UUID id, String name, BigDecimal price, boolean active) {}
