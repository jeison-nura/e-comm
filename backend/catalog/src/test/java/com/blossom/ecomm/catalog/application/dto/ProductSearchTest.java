package com.blossom.ecomm.catalog.application.dto;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blossom.ecomm.catalog.domain.exception.InvalidProductException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ProductSearchTest {

  private static ProductSearch search(Integer min, Integer max, int page, int size, String sort) {
    return new ProductSearch(
        null,
        null,
        min == null ? null : BigDecimal.valueOf(min),
        max == null ? null : BigDecimal.valueOf(max),
        false,
        page,
        size,
        sort,
        true);
  }

  @Test
  void acceptsOpenAndClosedPriceRanges() {
    assertThatCode(() -> search(null, 10, 0, 1, "name")).doesNotThrowAnyException();
    assertThatCode(() -> search(5, null, 0, 100, "price")).doesNotThrowAnyException();
    assertThatCode(() -> search(5, 5, 0, 10, "createdAt")).doesNotThrowAnyException();
  }

  @Test
  void rejectsBadPagingSortingAndRanges() {
    assertThatThrownBy(() -> search(null, null, -1, 10, "name"))
        .isInstanceOf(InvalidProductException.class);
    assertThatThrownBy(() -> search(null, null, 0, 0, "name"))
        .isInstanceOf(InvalidProductException.class);
    assertThatThrownBy(() -> search(null, null, 0, 101, "name"))
        .isInstanceOf(InvalidProductException.class);
    assertThatThrownBy(() -> search(null, null, 0, 10, "passwordHash"))
        .isInstanceOf(InvalidProductException.class);
    assertThatThrownBy(() -> search(10, 5, 0, 10, "name"))
        .isInstanceOf(InvalidProductException.class);
  }
}
