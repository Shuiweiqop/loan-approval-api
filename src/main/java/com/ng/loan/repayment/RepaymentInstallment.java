package com.ng.loan.repayment;

import com.ng.loan.application.LoanApplication;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "repayment_schedules")
public class RepaymentInstallment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private LoanApplication application;

    private Integer installmentNumber;
    private LocalDate dueDate;
    private BigDecimal principal;
    private BigDecimal interest;
    private BigDecimal remainingBalance;

    protected RepaymentInstallment() {
    }

    public RepaymentInstallment(LoanApplication application, RepaymentCalculator.Installment row) {
        this.application = application;
        this.installmentNumber = row.number();
        this.dueDate = row.dueDate();
        this.principal = row.principal();
        this.interest = row.interest();
        this.remainingBalance = row.remainingBalance();
    }

    public Integer getInstallmentNumber() {
        return installmentNumber;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public BigDecimal getPrincipal() {
        return principal;
    }

    public BigDecimal getInterest() {
        return interest;
    }

    public BigDecimal getRemainingBalance() {
        return remainingBalance;
    }
}
