package com.blossom.ecomm.orders.application.dto;

import java.util.UUID;

public record IdempotencyRecord(String requestHash, UUID orderId) {}
