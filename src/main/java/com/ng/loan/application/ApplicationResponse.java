package com.ng.loan.application;

import java.math.BigDecimal;
import java.time.Instant;

public record ApplicationResponse(
        Long id,
        Long productId,
        String productName,
        BigDecimal amount,
        Integer tenureMonths,
        ApplicationStatus status,
        Instant submittedAt
) {

    public static ApplicationResponse from(LoanApplication app) {
        return new ApplicationResponse(
                app.getId(),
                app.getProduct().getId(),
                app.getProduct().getName(),
                app.getAmount(),
                app.getTenureMonths(),
                app.getStatus(),
                app.getSubmittedAt()
        );
    }
}
