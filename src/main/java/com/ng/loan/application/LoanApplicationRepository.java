package com.ng.loan.application;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    // @EntityGraph loads product and applicant in the same query (a JOIN), which avoids
    // the N+1 problem and LazyInitializationException when the DTO is built outside a transaction.

    @EntityGraph(attributePaths = {"product", "applicant"})
    Optional<LoanApplication> findWithDetailsById(Long id);

    // Applicants only: the ownership check is part of the WHERE clause, so another
    // applicant's row is never loaded at all.
    @EntityGraph(attributePaths = {"product", "applicant"})
    Optional<LoanApplication> findWithDetailsByIdAndApplicantId(Long id, Long applicantId);

    @EntityGraph(attributePaths = {"product", "applicant"})
    List<LoanApplication> findByApplicantIdOrderByCreatedAtDesc(Long applicantId);

    @EntityGraph(attributePaths = {"product", "applicant"})
    List<LoanApplication> findByApplicantIdAndStatusOrderByCreatedAtDesc(Long applicantId, ApplicationStatus status);

    @EntityGraph(attributePaths = {"product", "applicant"})
    List<LoanApplication> findByStatusOrderByCreatedAtDesc(ApplicationStatus status);

    @EntityGraph(attributePaths = {"product", "applicant"})
    List<LoanApplication> findAllByOrderByCreatedAtDesc();
}
