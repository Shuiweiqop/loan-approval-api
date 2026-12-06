package com.ng.loan.repayment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Equal monthly installments (amortized loan).
 * payment = P * r / (1 - (1 + r)^-n), where r is the monthly rate and n the number of months.
 * Each month's interest is rounded to cents; the last installment absorbs any rounding difference
 * so the remaining balance ends at exactly 0.00.
 */
@Component
public class RepaymentCalculator {

    private static final MathContext MC = MathContext.DECIMAL128;
    private static final BigDecimal TWELVE_HUNDRED = new BigDecimal("1200");

    public List<Installment> calculate(BigDecimal principal, BigDecimal annualRatePercent,
                                       int months, LocalDate firstDueDate) {
        BigDecimal monthlyRate = annualRatePercent.divide(TWELVE_HUNDRED, MC);
        BigDecimal payment = monthlyPayment(principal, monthlyRate, months);

        List<Installment> installments = new ArrayList<>();
        BigDecimal balance = principal.setScale(2, RoundingMode.HALF_UP);

        for (int number = 1; number <= months; number++) {
            BigDecimal interest = balance.multiply(monthlyRate, MC).setScale(2, RoundingMode.HALF_UP);
            BigDecimal principalPart = (number == months)
                    ? balance
                    : payment.subtract(interest);
            balance = balance.subtract(principalPart);

            installments.add(new Installment(
                    number,
                    firstDueDate.plusMonths(number - 1L),
                    principalPart,
                    interest,
                    balance
            ));
        }
        return installments;
    }

    private BigDecimal monthlyPayment(BigDecimal principal, BigDecimal monthlyRate, int months) {
        if (monthlyRate.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }
        BigDecimal onePlusRatePowN = BigDecimal.ONE.add(monthlyRate).pow(months, MC);
        BigDecimal discount = BigDecimal.ONE.subtract(BigDecimal.ONE.divide(onePlusRatePowN, MC));
        return principal.multiply(monthlyRate, MC).divide(discount, MC).setScale(2, RoundingMode.HALF_UP);
    }

    public record Installment(int number, LocalDate dueDate, BigDecimal principal,
                              BigDecimal interest, BigDecimal remainingBalance) {

        public BigDecimal payment() {
            return principal.add(interest);
        }
    }
}
