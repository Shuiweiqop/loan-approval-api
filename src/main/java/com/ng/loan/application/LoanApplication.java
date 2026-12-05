package com.ng.loan.application;

import com.ng.loan.product.LoanProduct;
import com.ng.loan.user.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "loan_applications")
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicant_id")
    private User applicant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private LoanProduct product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "officer_id")
    private User officer;

    private BigDecimal amount;
    private Integer tenureMonths;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus status;

    private String rejectionReason;

    @Version
    private Long version;

    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    private Instant submittedAt;

    protected LoanApplication() {
    }

    public LoanApplication(User applicant, LoanProduct product,
                           BigDecimal amount, Integer tenureMonths) {
        this.applicant = applicant;
        this.product = product;
        this.amount = amount;
        this.tenureMonths = tenureMonths;
        this.status = ApplicationStatus.DRAFT;
    }

    public Long getId() {
        return id;
    }

    public User getApplicant() {
        return applicant;
    }

    public LoanProduct getProduct() {
        return product;
    }

    public User getOfficer() {
        return officer;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Integer getTenureMonths() {
        return tenureMonths;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }
}
