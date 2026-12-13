package com.blossom.ecomm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.blossom.ecomm.orders.application.port.out.OrderRepositoryPort;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MvcResult;

/** Real parallel requests against PostgreSQL. */
class ConcurrencyTest extends IntegrationTestSupport {

  @MockitoSpyBean OrderRepositoryPort orderRepository;

  @Test
  void onlyOneCustomerGetsTheLastUnit() throws Exception {
    String admin = adminToken();
    UUID product = stockedProduct(admin, 1);
    List<Callable<MvcResult>> purchases = new ArrayList<>();
    for (int i = 0; i < 6; i++) {
      String customer = customerToken();
      purchases.add(
          () -> mvc.perform(order(customer, UUID.randomUUID(), line(product, 1))).andReturn());
    }

    List<Integer> statuses = statuses(parallel(purchases));

    assertThat(statuses).containsOnly(201, 409);
    assertThat(statuses).filteredOn(s -> s == 201).hasSize(1);
    assertThat(stock(admin, product)).isZero();
  }

  @Test
  void concurrentRequestsWithTheSameKeyCreateOneOrder() throws Exception {
    String admin = adminToken();
    String customer = customerToken();
    UUID product = stockedProduct(admin, 10);
    UUID key = UUID.randomUUID();
    Callable<MvcResult> purchase =
        () -> mvc.perform(order(customer, key, line(product, 1))).andReturn();

    List<MvcResult> results = parallel(java.util.Collections.nCopies(6, purchase));

    assertThat(statuses(results)).containsOnly(201);
    List<String> ids = new ArrayList<>();
    for (MvcResult result : results) {
      ids.add(JsonPath.read(result.getResponse().getContentAsString(), "$.id"));
    }
    assertThat(ids).containsOnly(ids.getFirst());
    assertThat(stock(admin, product)).isEqualTo(9);
  }

  @Test
  void oppositeLineOrderDoesNotDeadlock() throws Exception {
    String admin = adminToken();
    UUID a = stockedProduct(admin, 20);
    UUID b = stockedProduct(admin, 20);
    List<Callable<MvcResult>> purchases = new ArrayList<>();
    for (int i = 0; i < 10; i++) {
      String customer = customerToken();
      String items = i % 2 == 0 ? line(a, 1) + "," + line(b, 1) : line(b, 1) + "," + line(a, 1);
      purchases.add(() -> mvc.perform(order(customer, UUID.randomUUID(), items)).andReturn());
    }

    assertThat(statuses(parallel(purchases))).containsOnly(201);
    assertThat(stock(admin, a)).isEqualTo(10);
    assertThat(stock(admin, b)).isEqualTo(10);
  }

  @Test
  void concurrentRestocksAccumulate() throws Exception {
    String admin = adminToken();
    UUID product = stockedProduct(admin, 1);
    Callable<Object> restock =
        () -> {
          restock(admin, product, 5);
          return null;
        };

    parallel(java.util.Collections.nCopies(8, restock));

    assertThat(stock(admin, product)).isEqualTo(41);
  }

  @Test
  void aFailureAfterDeductingStockRollsBackStockMovementsAndKey() throws Exception {
    String admin = adminToken();
    String customer = customerToken();
    UUID product = stockedProduct(admin, 4);
    UUID key = UUID.randomUUID();
    doThrow(new IllegalStateException("boom")).when(orderRepository).save(any());

    assertThat(mvc.perform(order(customer, key, line(product, 2))).andReturn())
        .extracting(r -> r.getResponse().getStatus())
        .isEqualTo(500);

    assertThat(stock(admin, product)).isEqualTo(4);
    String movements =
        mvc.perform(as(admin, get("/api/admin/inventory/{id}/movements", product)))
            .andReturn()
            .getResponse()
            .getContentAsString();
    assertThat((List<?>) JsonPath.read(movements, "$")).hasSize(1);

    org.mockito.Mockito.reset(orderRepository);
    assertThat(mvc.perform(order(customer, key, line(product, 2))).andReturn())
        .extracting(r -> r.getResponse().getStatus())
        .isEqualTo(201);
  }

  private int stock(String admin, UUID product) throws Exception {
    String body =
        mvc.perform(as(admin, get("/api/admin/inventory/{id}", product)))
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.availableQuantity");
  }

  private static List<Integer> statuses(List<MvcResult> results) {
    return results.stream().map(r -> r.getResponse().getStatus()).toList();
  }

  /** Releases all tasks at the same instant. */
  private static <T> List<T> parallel(List<Callable<T>> tasks) throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
    try {
      CountDownLatch start = new CountDownLatch(1);
      List<Future<T>> futures = new ArrayList<>();
      for (Callable<T> task : tasks) {
        futures.add(
            pool.submit(
                () -> {
                  start.await();
                  return task.call();
                }));
      }
      start.countDown();
      List<T> results = new ArrayList<>();
      for (Future<T> future : futures) {
        results.add(future.get(60, TimeUnit.SECONDS));
      }
      return results;
    } finally {
      pool.shutdownNow();
    }
  }
}
