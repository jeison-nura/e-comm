package com.blossom.ecomm.catalog.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blossom.ecomm.catalog.application.dto.ProductSearch;
import com.blossom.ecomm.catalog.domain.exception.InvalidProductException;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProductTest {

  private static Product product(String name, BigDecimal price) {
    return Product.create(name, "Desc", "cat", price, Instant.EPOCH);
  }

  @ParameterizedTest
  @ValueSource(strings = {"0", "-1", "1.001", "10000000000"})
  void rejectsInvalidPrices(String price) {
    assertThatThrownBy(() -> product("Mug", new BigDecimal(price)))
        .isInstanceOf(InvalidProductException.class);
  }

  @Test
  void normalizesTextAndPriceScaleAndRejectsBlankNames() {
    Product mug = product("  Mug ", new BigDecimal("2.5"));

    assertThat(mug.name()).isEqualTo("Mug");
    assertThat(mug.price()).isEqualTo(new BigDecimal("2.50"));
    assertThat(mug.deactivate(Instant.EPOCH).active()).isFalse();
    assertThatThrownBy(() -> product(" ", BigDecimal.ONE))
        .isInstanceOf(InvalidProductException.class);
    assertThatThrownBy(() -> product("x".repeat(151), BigDecimal.ONE))
        .isInstanceOf(InvalidProductException.class);
  }

  @Test
  void rejectsInvertedPriceRange() {
    assertThatThrownBy(
            () ->
                new ProductSearch(
                    null, null, BigDecimal.TEN, BigDecimal.ONE, false, 0, 10, "name", true))
        .isInstanceOf(InvalidProductException.class);
  }
}
