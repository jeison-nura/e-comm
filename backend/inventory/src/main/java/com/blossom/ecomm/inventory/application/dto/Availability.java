package com.blossom.ecomm.inventory.application.dto;

import java.util.UUID;

/** Public stock information, visible to everyone (ADR 0003). */
public record Availability(UUID productId, boolean available, int quantity) {}
