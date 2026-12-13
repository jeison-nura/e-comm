package com.blossom.ecomm.inventory.application.dto;

import java.util.UUID;

/** What inventory needs to know about a product. */
public record StockedProduct(UUID id, String name, boolean active) {}
