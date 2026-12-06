package com.ng.loan.application;

import com.ng.loan.product.LoanProduct;
import com.ng.loan.user.User;
import jakarta.persistence.*;
import org.hibernate.annotations.Generated;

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

    // Filled by the database default. @Generated makes Hibernate read it back after the
    // INSERT, otherwise the create response would return createdAt = null.
    @Generated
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

    public void submit() {
        requireStatus(ApplicationStatus.DRAFT, ApplicationStatus.SUBMITTED);
        this.status = ApplicationStatus.SUBMITTED;
        this.submittedAt = Instant.now();
    }

    public void assign(User officer) {
        requireStatus(ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW);
        this.officer = officer;
        this.status = ApplicationStatus.UNDER_REVIEW;
    }

    public void approve(User officer) {
        requireStatus(ApplicationStatus.UNDER_REVIEW, ApplicationStatus.APPROVED);
        requireAssignedOfficer(officer);
        this.status = ApplicationStatus.APPROVED;
    }

    public void reject(User officer, String reason) {
        requireStatus(ApplicationStatus.UNDER_REVIEW, ApplicationStatus.REJECTED);
        requireAssignedOfficer(officer);
        this.rejectionReason = reason;
        this.status = ApplicationStatus.REJECTED;
    }

    public boolean isOwnedBy(User user) {
        return this.applicant.getId().equals(user.getId());
    }

    private void requireStatus(ApplicationStatus expected, ApplicationStatus target) {
        if (this.status != expected) {
            throw new InvalidStatusTransitionException(this.status, target);
        }
    }

    private void requireAssignedOfficer(User officer) {
        if (this.officer == null || !this.officer.getId().equals(officer.getId())) {
            throw new NotAssignedOfficerException();
        }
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
