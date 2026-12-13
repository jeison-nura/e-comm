package com.blossom.ecomm.orders.application.usecase;

import com.blossom.ecomm.orders.application.dto.CreateOrderCommand;
import com.blossom.ecomm.orders.application.dto.IdempotencyRecord;
import com.blossom.ecomm.orders.application.dto.OrderPage;
import com.blossom.ecomm.orders.application.dto.OrderResult;
import com.blossom.ecomm.orders.application.dto.PurchasableProduct;
import com.blossom.ecomm.orders.application.port.in.CreateOrderUseCase;
import com.blossom.ecomm.orders.application.port.in.OrderQueryUseCase;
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
import com.blossom.ecomm.orders.domain.model.OrderItem;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class OrderService implements CreateOrderUseCase, OrderQueryUseCase {

  private final OrderRepositoryPort orders;
  private final IdempotencyRepositoryPort idempotency;
  private final ProductCatalogPort catalog;
  private final StockDeductionPort stock;
  private final OrdersTransactionPort transaction;
  private final Clock clock;
  private final int maxLines;
  private final int maxQuantity;

  public OrderService(
      OrderRepositoryPort orders,
      IdempotencyRepositoryPort idempotency,
      ProductCatalogPort catalog,
      StockDeductionPort stock,
      OrdersTransactionPort transaction,
      Clock clock,
      int maxLines,
      int maxQuantity) {
    this.orders = orders;
    this.idempotency = idempotency;
    this.catalog = catalog;
    this.stock = stock;
    this.transaction = transaction;
    this.clock = clock;
    this.maxLines = maxLines;
    this.maxQuantity = maxQuantity;
  }

  @Override
  public OrderResult execute(CreateOrderCommand command) {
    TreeMap<UUID, Integer> quantities = quantitiesByProduct(command.lines());
    String hash = hash(quantities);
    UUID customerId = command.customerId();
    UUID key = command.idempotencyKey();

    Optional<IdempotencyRecord> previous = idempotency.find(customerId, key);
    if (previous.isPresent()) {
      return replay(customerId, previous.get(), hash);
    }

    Optional<Order> created =
        transaction.execute(() -> claimAndPlace(customerId, key, hash, quantities));

    return created
        .map(OrderResult::from)
        .orElseGet(
            () ->
                replay(
                    customerId,
                    idempotency
                        .find(customerId, key)
                        .orElseThrow(IdempotencyConflictException::new),
                    hash));
  }

  /** Empty when another request already holds the key. */
  private Optional<Order> claimAndPlace(
      UUID customerId, UUID key, String hash, TreeMap<UUID, Integer> quantities) {
    UUID orderId = UUID.randomUUID();
    // The key is claimed first: the unique constraint is the concurrency guarantee.
    if (!idempotency.claim(customerId, key, hash, orderId, clock.instant())) {
      return Optional.empty();
    }
    return Optional.of(placeOrder(orderId, customerId, quantities));
  }

  private Order placeOrder(UUID orderId, UUID customerId, TreeMap<UUID, Integer> quantities) {
    List<UUID> productIds = List.copyOf(quantities.keySet());
    Map<UUID, PurchasableProduct> products =
        catalog.findPurchasable(productIds).stream()
            .collect(Collectors.toMap(PurchasableProduct::id, Function.identity()));
    List<UUID> unavailable = productIds.stream().filter(id -> !products.containsKey(id)).toList();
    if (!unavailable.isEmpty()) {
      throw new ProductNotPurchasableException(unavailable);
    }

    stock.deduct(quantities, orderId, customerId);

    List<OrderItem> items =
        quantities.entrySet().stream()
            .map(
                e -> {
                  PurchasableProduct p = products.get(e.getKey());
                  return OrderItem.of(p.id(), p.name(), e.getValue(), p.price());
                })
            .toList();
    return orders.save(Order.create(orderId, customerId, items, clock.instant()));
  }

  @Override
  public OrderPage<OrderResult> history(UUID customerId, int page, int size) {
    if (page < 0 || size < 1 || size > 100) {
      throw new InvalidOrderException("page must be >= 0 and size between 1 and 100");
    }
    OrderPage<Order> found = orders.findByUserId(customerId, page, size);
    return new OrderPage<>(
        found.content().stream().map(OrderResult::from).toList(),
        found.page(),
        found.size(),
        found.totalElements(),
        found.totalPages());
  }

  @Override
  public OrderResult get(UUID customerId, UUID orderId) {
    return orders
        .findByIdAndUserId(orderId, customerId)
        .map(OrderResult::from)
        .orElseThrow(() -> new OrderNotFoundException(orderId));
  }

  private OrderResult replay(UUID customerId, IdempotencyRecord record, String hash) {
    if (!record.requestHash().equals(hash)) {
      throw new IdempotencyConflictException();
    }
    return get(customerId, record.orderId());
  }

  private TreeMap<UUID, Integer> quantitiesByProduct(List<CreateOrderCommand.Line> lines) {
    if (lines == null || lines.isEmpty() || lines.size() > maxLines) {
      throw new InvalidOrderException("An order needs between 1 and " + maxLines + " lines");
    }
    TreeMap<UUID, Integer> quantities = new TreeMap<>();
    for (CreateOrderCommand.Line line : lines) {
      if (line.quantity() < 1 || line.quantity() > maxQuantity) {
        throw new InvalidOrderException(
            "Quantity must be between 1 and " + maxQuantity);
      }
      if (quantities.put(line.productId(), line.quantity()) != null) {
        throw new InvalidOrderException("Each product may appear only once");
      }
    }
    return quantities;
  }

  /** Stable regardless of line order, because the map is sorted by product id. */
  private static String hash(TreeMap<UUID, Integer> quantities) {
    StringBuilder canonical = new StringBuilder();
    quantities.forEach((id, q) -> canonical.append(id).append(':').append(q).append(';'));
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(canonical.toString().getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
