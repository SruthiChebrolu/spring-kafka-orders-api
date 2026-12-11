package com.sruthi.orders.order;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record OrderRequest(
    @NotBlank String product,
    @Min(1) @Max(1000) int quantity,
    @NotNull @DecimalMin(value = "0.01") BigDecimal unitPrice) {
}
