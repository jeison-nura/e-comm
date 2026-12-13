package com.blossom.ecomm.inventory.presentation.rest;

import com.blossom.ecomm.inventory.domain.exception.InvalidStockOperationException;
import com.blossom.ecomm.inventory.domain.exception.UnknownProductException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class InventoryExceptionHandler {

  @ExceptionHandler(UnknownProductException.class)
  ProblemDetail notFound(UnknownProductException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
  }

  @ExceptionHandler(InvalidStockOperationException.class)
  ProblemDetail badRequest(InvalidStockOperationException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
  }
}
