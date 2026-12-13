package com.blossom.ecomm.inventory.application.dto;

import java.util.List;
import java.util.function.Function;

public record StockPage<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

  public <R> StockPage<R> map(Function<T, R> mapper) {
    return new StockPage<>(
        content.stream().map(mapper).toList(), page, size, totalElements, totalPages);
  }
}
