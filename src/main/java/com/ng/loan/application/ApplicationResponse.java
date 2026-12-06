package com.ng.loan.application;

import java.math.BigDecimal;
import java.time.Instant;

public record ApplicationResponse(
        Long id,
        Long productId,
        String productName,
        String applicantEmail,
        BigDecimal amount,
        Integer tenureMonths,
        ApplicationStatus status,
        Long officerId,
        String rejectionReason,
        Instant createdAt,
        Instant submittedAt
) {

    public static ApplicationResponse from(LoanApplication app) {
        return new ApplicationResponse(
                app.getId(),
                app.getProduct().getId(),
                app.getProduct().getName(),
                app.getApplicant().getEmail(),
                app.getAmount(),
                app.getTenureMonths(),
                app.getStatus(),
                app.getOfficer() == null ? null : app.getOfficer().getId(),
                app.getRejectionReason(),
                app.getCreatedAt(),
                app.getSubmittedAt()
        );
    }
}
