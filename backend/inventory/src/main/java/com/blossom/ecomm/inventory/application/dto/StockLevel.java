package com.blossom.ecomm.inventory.application.dto;

import java.util.UUID;

public record StockLevel(UUID productId, String productName, boolean active, int availableQuantity) {}
