package com.blossom.ecomm.inventory.application.dto;

import java.util.UUID;

/** Public contract. */
public record StockDeduction(UUID productId, int quantity) {}
