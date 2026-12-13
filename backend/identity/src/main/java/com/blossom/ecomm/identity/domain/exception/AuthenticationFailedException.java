package com.blossom.ecomm.identity.domain.exception;

/** Bad credentials or unusable refresh token. Messages never reveal which part failed. */
public class AuthenticationFailedException extends RuntimeException {
  public AuthenticationFailedException(String message) {
    super(message);
  }
}
