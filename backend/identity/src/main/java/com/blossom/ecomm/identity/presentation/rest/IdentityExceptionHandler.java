package com.blossom.ecomm.identity.presentation.rest;

import com.blossom.ecomm.identity.domain.exception.AuthenticationFailedException;
import com.blossom.ecomm.identity.domain.exception.EmailAlreadyUsedException;
import com.blossom.ecomm.identity.domain.exception.InvalidUserDataException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class IdentityExceptionHandler {

  @ExceptionHandler(AuthenticationFailedException.class)
  ProblemDetail unauthorized(AuthenticationFailedException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
  }

  @ExceptionHandler(EmailAlreadyUsedException.class)
  ProblemDetail conflict(EmailAlreadyUsedException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
  }

  @ExceptionHandler(InvalidUserDataException.class)
  ProblemDetail badRequest(InvalidUserDataException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
  }
}
