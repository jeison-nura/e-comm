package com.blossom.ecomm.orders.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** What orders needs from a product to sell it. */
public record PurchasableProduct(UUID id, String name, BigDecimal price) {}
