package com.blossom.ecomm.orders.domain.exception;

public class IdempotencyConflictException extends RuntimeException {
  public IdempotencyConflictException() {
    super("This Idempotency-Key was already used with a different request");
  }
}
