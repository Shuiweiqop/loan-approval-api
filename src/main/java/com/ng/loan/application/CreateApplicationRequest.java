package com.ng.loan.application;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateApplicationRequest(
        @NotNull Long productId,
        @NotNull @Positive BigDecimal amount,
        @NotNull @Positive Integer tenureMonths
) {
}
