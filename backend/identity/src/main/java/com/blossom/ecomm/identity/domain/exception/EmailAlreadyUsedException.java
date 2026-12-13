package com.blossom.ecomm.identity.domain.exception;

public class EmailAlreadyUsedException extends RuntimeException {
  public EmailAlreadyUsedException() {
    super("Email is already registered");
  }
}
