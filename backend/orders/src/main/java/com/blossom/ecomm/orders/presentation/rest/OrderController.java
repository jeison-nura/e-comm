package com.blossom.ecomm.orders.presentation.rest;

import com.blossom.ecomm.orders.application.dto.CreateOrderCommand;
import com.blossom.ecomm.orders.application.dto.OrderPage;
import com.blossom.ecomm.orders.application.dto.OrderResult;
import com.blossom.ecomm.orders.application.port.in.CreateOrderUseCase;
import com.blossom.ecomm.orders.application.port.in.OrderQueryUseCase;
import com.blossom.ecomm.orders.presentation.request.CreateOrderRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@PreAuthorize("hasRole('CUSTOMER')")
public class OrderController {

  private final CreateOrderUseCase createOrder;
  private final OrderQueryUseCase queries;

  public OrderController(CreateOrderUseCase createOrder, OrderQueryUseCase queries) {
    this.createOrder = createOrder;
    this.queries = queries;
  }

  @PostMapping
  public ResponseEntity<OrderResult> create(
      @RequestHeader("Idempotency-Key") UUID idempotencyKey,
      @Valid @RequestBody CreateOrderRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    OrderResult order =
        createOrder.execute(
            new CreateOrderCommand(
                customer(jwt),
                idempotencyKey,
                request.items().stream()
                    .map(i -> new CreateOrderCommand.Line(i.productId(), i.quantity()))
                    .toList()));
    return ResponseEntity.created(URI.create("/api/orders/" + order.id())).body(order);
  }

  @GetMapping("/me")
  public OrderPage<OrderResult> history(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size,
      @AuthenticationPrincipal Jwt jwt) {
    return queries.history(customer(jwt), page, size);
  }

  @GetMapping("/{id}")
  public OrderResult get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    return queries.get(customer(jwt), id);
  }

  private static UUID customer(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }
}
