package com.blossom.ecomm.catalog.presentation.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateProductRequest(
    @NotBlank @Size(max = 150) String name,
    @NotBlank @Size(max = 2000) String description,
    @NotBlank @Size(max = 80) String category,
    @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
    @NotNull Boolean active,
    @NotNull Long version) {}
