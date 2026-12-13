package com.blossom.ecomm.orders.presentation.rest;

import com.blossom.ecomm.orders.domain.exception.IdempotencyConflictException;
import com.blossom.ecomm.orders.domain.exception.InsufficientStockException;
import com.blossom.ecomm.orders.domain.exception.InvalidOrderException;
import com.blossom.ecomm.orders.domain.exception.OrderNotFoundException;
import com.blossom.ecomm.orders.domain.exception.ProductNotPurchasableException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class OrdersExceptionHandler {

  @ExceptionHandler(InsufficientStockException.class)
  ProblemDetail insufficientStock(InsufficientStockException e) {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    problem.setProperty("code", "INSUFFICIENT_STOCK");
    problem.setProperty("productId", e.productId());
    return problem;
  }

  @ExceptionHandler(ProductNotPurchasableException.class)
  ProblemDetail notPurchasable(ProductNotPurchasableException e) {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    problem.setProperty("code", "PRODUCT_NOT_PURCHASABLE");
    problem.setProperty("productIds", e.productIds());
    return problem;
  }

  @ExceptionHandler(IdempotencyConflictException.class)
  ProblemDetail idempotency(IdempotencyConflictException e) {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    problem.setProperty("code", "IDEMPOTENCY_KEY_REUSED");
    return problem;
  }

  @ExceptionHandler(OrderNotFoundException.class)
  ProblemDetail notFound(OrderNotFoundException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
  }

  @ExceptionHandler(InvalidOrderException.class)
  ProblemDetail badRequest(InvalidOrderException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
  }
}
