package com.ng.loan.repayment;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InstallmentResponse(
        Integer number,
        LocalDate dueDate,
        BigDecimal payment,
        BigDecimal principal,
        BigDecimal interest,
        BigDecimal remainingBalance
) {

    public static InstallmentResponse from(RepaymentInstallment installment) {
        return new InstallmentResponse(
                installment.getInstallmentNumber(),
                installment.getDueDate(),
                installment.getPrincipal().add(installment.getInterest()),
                installment.getPrincipal(),
                installment.getInterest(),
                installment.getRemainingBalance()
        );
    }
}
