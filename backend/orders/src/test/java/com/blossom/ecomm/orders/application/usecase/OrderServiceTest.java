package com.blossom.ecomm.orders.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecomm.orders.application.dto.CreateOrderCommand;
import com.blossom.ecomm.orders.application.dto.CreateOrderCommand.Line;
import com.blossom.ecomm.orders.application.dto.IdempotencyRecord;
import com.blossom.ecomm.orders.application.dto.PurchasableProduct;
import com.blossom.ecomm.orders.application.port.out.IdempotencyRepositoryPort;
import com.blossom.ecomm.orders.application.port.out.OrderRepositoryPort;
import com.blossom.ecomm.orders.application.port.out.OrdersTransactionPort;
import com.blossom.ecomm.orders.application.port.out.ProductCatalogPort;
import com.blossom.ecomm.orders.application.port.out.StockDeductionPort;
import com.blossom.ecomm.orders.domain.exception.IdempotencyConflictException;
import com.blossom.ecomm.orders.domain.exception.InvalidOrderException;
import com.blossom.ecomm.orders.domain.exception.OrderNotFoundException;
import com.blossom.ecomm.orders.domain.exception.ProductNotPurchasableException;
import com.blossom.ecomm.orders.domain.model.Order;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

  @Mock OrderRepositoryPort orders;
  @Mock IdempotencyRepositoryPort idempotency;
  @Mock ProductCatalogPort catalog;
  @Mock StockDeductionPort stock;

  private final UUID customer = UUID.randomUUID();
  private final UUID key = UUID.randomUUID();
  private final UUID product = UUID.randomUUID();

  private OrderService service() {
    OrdersTransactionPort direct =
        new OrdersTransactionPort() {
          @Override
          public <T> T execute(Supplier<T> work) {
            return work.get();
          }
        };
    return new OrderService(orders, idempotency, catalog, stock, direct, Clock.systemUTC(), 50, 1000);
  }

  private CreateOrderCommand command(Line... lines) {
    return new CreateOrderCommand(customer, key, List.of(lines));
  }

  @Test
  void pricesComeFromTheCatalogAndTheTotalIsComputed() {
    when(idempotency.claim(any(), any(), anyString(), any(), any())).thenReturn(true);
    when(catalog.findPurchasable(List.of(product)))
        .thenReturn(List.of(new PurchasableProduct(product, "Mug", new BigDecimal("2.50"))));
    when(orders.save(any())).thenAnswer(i -> i.getArgument(0));

    var result = service().execute(command(new Line(product, 3)));

    assertThat(result.total()).isEqualByComparingTo("7.50");
    assertThat(result.items()).singleElement().extracting("productName").isEqualTo("Mug");
  }

  @Test
  void unavailableProductsNeverReachInventory() {
    when(idempotency.claim(any(), any(), anyString(), any(), any())).thenReturn(true);
    when(catalog.findPurchasable(List.of(product))).thenReturn(List.of());

    assertThatThrownBy(() -> service().execute(command(new Line(product, 1))))
        .isInstanceOf(ProductNotPurchasableException.class);
    verify(stock, never()).deduct(any(), any(), any());
  }

  @Test
  void aKeyUsedForAnotherRequestConflicts() {
    when(idempotency.find(customer, key))
        .thenReturn(Optional.of(new IdempotencyRecord("other-hash", UUID.randomUUID())));

    assertThatThrownBy(() -> service().execute(command(new Line(product, 1))))
        .isInstanceOf(IdempotencyConflictException.class);
  }

  @Test
  void losingTheClaimReplaysTheWinnersOrder() {
    UUID orderId = UUID.randomUUID();
    Order winner =
        Order.create(
            orderId,
            customer,
            List.of(
                com.blossom.ecomm.orders.domain.model.OrderItem.of(
                    product, "Mug", 1, BigDecimal.ONE)),
            Clock.systemUTC().instant());
    var hash = org.mockito.ArgumentCaptor.forClass(String.class);
    when(idempotency.claim(any(), any(), hash.capture(), any(), any())).thenReturn(false);
    when(idempotency.find(customer, key))
        .thenReturn(Optional.empty())
        .thenAnswer(i -> Optional.of(new IdempotencyRecord(hash.getValue(), orderId)));
    when(orders.findByIdAndUserId(orderId, customer)).thenReturn(Optional.of(winner));

    assertThat(service().execute(command(new Line(product, 1))).id()).isEqualTo(orderId);
    verify(orders, never()).save(any());
  }

  @Test
  void validatesLinesPagingAndOwnership() {
    Line line = new Line(product, 1);
    assertThatThrownBy(() -> service().execute(command()))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> service().execute(command(line, line)))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> service().execute(command(new Line(product, 1001))))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> service().history(customer, 0, 0))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> service().get(customer, UUID.randomUUID()))
        .isInstanceOf(OrderNotFoundException.class);
  }

  @Test
  void rejectsMissingAndOutOfRangeRequests() {
    assertThatThrownBy(() -> service().execute(new CreateOrderCommand(customer, key, null)))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(
            () ->
                service()
                    .execute(
                        new CreateOrderCommand(
                            customer,
                            key,
                            java.util.stream.IntStream.range(0, 51)
                                .mapToObj(i -> new Line(UUID.randomUUID(), 1))
                                .toList())))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> service().execute(command(new Line(product, 0))))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> service().history(customer, -1, 10))
        .isInstanceOf(InvalidOrderException.class);
    assertThatThrownBy(() -> service().history(customer, 0, 101))
        .isInstanceOf(InvalidOrderException.class);
  }
}
