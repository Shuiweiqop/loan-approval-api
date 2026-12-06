package com.ng.loan.application;

import com.ng.loan.audit.AuditLog;
import com.ng.loan.audit.AuditLogRepository;
import com.ng.loan.product.LoanProduct;
import com.ng.loan.product.LoanProductRepository;
import com.ng.loan.repayment.RepaymentCalculator;
import com.ng.loan.repayment.RepaymentInstallment;
import com.ng.loan.repayment.RepaymentInstallmentRepository;
import com.ng.loan.user.Role;
import com.ng.loan.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ApplicationService {

    private final LoanApplicationRepository applicationRepository;
    private final LoanProductRepository productRepository;
    private final RepaymentInstallmentRepository installmentRepository;
    private final RepaymentCalculator repaymentCalculator;
    private final AuditLogRepository auditLogRepository;

    public ApplicationService(LoanApplicationRepository applicationRepository,
                              LoanProductRepository productRepository,
                              RepaymentInstallmentRepository installmentRepository,
                              RepaymentCalculator repaymentCalculator,
                              AuditLogRepository auditLogRepository) {
        this.applicationRepository = applicationRepository;
        this.productRepository = productRepository;
        this.installmentRepository = installmentRepository;
        this.repaymentCalculator = repaymentCalculator;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public LoanApplication createDraft(User applicant, CreateApplicationRequest request) {
        LoanProduct product = productRepository.findById(request.productId())
                .orElseThrow(() -> new InvalidApplicationException("Product not found"));

        if (request.amount().compareTo(product.getMinAmount()) < 0
                || request.amount().compareTo(product.getMaxAmount()) > 0) {
            throw new InvalidApplicationException("Amount must be between "
                    + product.getMinAmount() + " and " + product.getMaxAmount());
        }

        if (request.tenureMonths() < product.getMinTenureMonths()
                || request.tenureMonths() > product.getMaxTenureMonths()) {
            throw new InvalidApplicationException("Tenure must be between "
                    + product.getMinTenureMonths() + " and " + product.getMaxTenureMonths() + " months");
        }

        LoanApplication application = applicationRepository.save(new LoanApplication(
                applicant, product, request.amount(), request.tenureMonths()));
        logTransition(application, applicant, null, null);
        return application;
    }

    @Transactional(readOnly = true)
    public List<LoanApplication> list(User user, ApplicationStatus status) {
        if (user.getRole() == Role.APPLICANT) {
            return status == null
                    ? applicationRepository.findByApplicantIdOrderByCreatedAtDesc(user.getId())
                    : applicationRepository.findByApplicantIdAndStatusOrderByCreatedAtDesc(user.getId(), status);
        }
        return status == null
                ? applicationRepository.findAllByOrderByCreatedAtDesc()
                : applicationRepository.findByStatusOrderByCreatedAtDesc(status);
    }

    @Transactional(readOnly = true)
    public LoanApplication get(User user, Long id) {
        return findVisible(user, id);
    }

    @Transactional
    public LoanApplication submit(User applicant, Long id) {
        LoanApplication application = findVisible(applicant, id);
        ApplicationStatus from = application.getStatus();
        application.submit();
        logTransition(application, applicant, from, null);
        return application;
    }

    @Transactional
    public LoanApplication assign(User officer, Long id) {
        LoanApplication application = findVisible(officer, id);
        ApplicationStatus from = application.getStatus();
        application.assign(officer);
        logTransition(application, officer, from, null);
        return application;
    }

    // Approval and schedule creation run in one transaction: if saving the schedule fails,
    // the approval is rolled back too, so there is never an APPROVED loan without a schedule.
    @Transactional
    public LoanApplication approve(User officer, Long id) {
        LoanApplication application = findVisible(officer, id);
        ApplicationStatus from = application.getStatus();
        application.approve(officer);
        logTransition(application, officer, from, null);

        List<RepaymentInstallment> schedule = repaymentCalculator.calculate(
                        application.getAmount(),
                        application.getProduct().getAnnualInterestRate(),
                        application.getTenureMonths(),
                        LocalDate.now().plusMonths(1))
                .stream()
                .map(row -> new RepaymentInstallment(application, row))
                .toList();
        installmentRepository.saveAll(schedule);
        return application;
    }

    @Transactional(readOnly = true)
    public List<RepaymentInstallment> schedule(User user, Long id) {
        LoanApplication application = findVisible(user, id);
        if (application.getStatus() != ApplicationStatus.APPROVED) {
            throw new ScheduleNotAvailableException(id, application.getStatus());
        }
        return installmentRepository.findByApplicationIdOrderByInstallmentNumber(id);
    }

    @Transactional
    public LoanApplication reject(User officer, Long id, String reason) {
        LoanApplication application = findVisible(officer, id);
        ApplicationStatus from = application.getStatus();
        application.reject(officer, reason);
        logTransition(application, officer, from, reason);
        return application;
    }

    @Transactional(readOnly = true)
    public List<AuditLog> history(User user, Long id) {
        findVisible(user, id);
        return auditLogRepository.findByApplicationIdOrderByIdAsc(id);
    }

    // Written in the same transaction as the status change, so a change is never saved without its log entry.
    private void logTransition(LoanApplication application, User actor, ApplicationStatus from, String note) {
        auditLogRepository.save(new AuditLog(application, actor, from, application.getStatus(), note));
    }

    // Applicants can only see their own applications. The filter is in the query itself, and
    // someone else's ID returns 404, not 403, so the existence of the ID is not revealed.
    private LoanApplication findVisible(User user, Long id) {
        Optional<LoanApplication> found = user.getRole() == Role.APPLICANT
                ? applicationRepository.findWithDetailsByIdAndApplicantId(id, user.getId())
                : applicationRepository.findWithDetailsById(id);
        return found.orElseThrow(() -> new ApplicationNotFoundException(id));
    }
}
