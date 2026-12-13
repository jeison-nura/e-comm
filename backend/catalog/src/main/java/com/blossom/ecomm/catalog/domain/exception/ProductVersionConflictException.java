package com.blossom.ecomm.catalog.domain.exception;

public class ProductVersionConflictException extends RuntimeException {
  public ProductVersionConflictException() {
    super("The product was modified by someone else. Reload and try again.");
  }
}
