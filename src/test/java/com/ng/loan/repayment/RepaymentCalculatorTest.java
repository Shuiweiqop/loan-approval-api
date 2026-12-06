package com.ng.loan.repayment;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RepaymentCalculatorTest {

    private final RepaymentCalculator calculator = new RepaymentCalculator();
    private final LocalDate firstDue = LocalDate.of(2027, 1, 15);

    @Test
    void twelveThousandAtTwelvePercentOverTwelveMonths() {
        List<RepaymentCalculator.Installment> rows =
                calculator.calculate(new BigDecimal("12000.00"), new BigDecimal("12.00"), 12, firstDue);

        assertThat(rows).hasSize(12);

        RepaymentCalculator.Installment first = rows.get(0);
        assertThat(first.payment()).isEqualByComparingTo("1066.19");
        assertThat(first.interest()).isEqualByComparingTo("120.00");
        assertThat(first.principal()).isEqualByComparingTo("946.19");
        assertThat(first.remainingBalance()).isEqualByComparingTo("11053.81");

        RepaymentCalculator.Installment last = rows.get(11);
        assertThat(last.principal()).isEqualByComparingTo("1055.58");
        assertThat(last.interest()).isEqualByComparingTo("10.56");
        assertThat(last.remainingBalance()).isEqualByComparingTo("0.00");
    }

    @Test
    void principalPartsAddUpToTheLoanAmountExactly() {
        List<RepaymentCalculator.Installment> rows =
                calculator.calculate(new BigDecimal("20000"), new BigDecimal("6.50"), 24, firstDue);

        BigDecimal totalPrincipal = rows.stream()
                .map(RepaymentCalculator.Installment::principal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(totalPrincipal).isEqualByComparingTo("20000.00");
        assertThat(rows.get(0).payment()).isEqualByComparingTo("890.93");
        assertThat(rows.get(23).remainingBalance()).isEqualByComparingTo("0.00");
    }

    @Test
    void zeroInterestSplitsPrincipalEvenly() {
        List<RepaymentCalculator.Installment> rows =
                calculator.calculate(new BigDecimal("12000"), BigDecimal.ZERO, 12, firstDue);

        assertThat(rows).allSatisfy(row -> {
            assertThat(row.principal()).isEqualByComparingTo("1000.00");
            assertThat(row.interest()).isEqualByComparingTo("0.00");
        });
    }

    @Test
    void dueDatesAreOneMonthApart() {
        List<RepaymentCalculator.Installment> rows =
                calculator.calculate(new BigDecimal("12000"), new BigDecimal("12"), 3, firstDue);

        assertThat(rows).extracting(RepaymentCalculator.Installment::dueDate)
                .containsExactly(LocalDate.of(2027, 1, 15), LocalDate.of(2027, 2, 15), LocalDate.of(2027, 3, 15));
    }
}
