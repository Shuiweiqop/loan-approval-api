package com.ng.loan.application;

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

@Service
public class ApplicationService {

    private final LoanApplicationRepository applicationRepository;
    private final LoanProductRepository productRepository;
    private final RepaymentInstallmentRepository installmentRepository;
    private final RepaymentCalculator repaymentCalculator;

    public ApplicationService(LoanApplicationRepository applicationRepository,
                              LoanProductRepository productRepository,
                              RepaymentInstallmentRepository installmentRepository,
                              RepaymentCalculator repaymentCalculator) {
        this.applicationRepository = applicationRepository;
        this.productRepository = productRepository;
        this.installmentRepository = installmentRepository;
        this.repaymentCalculator = repaymentCalculator;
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

        LoanApplication application = new LoanApplication(
                applicant, product, request.amount(), request.tenureMonths());
        return applicationRepository.save(application);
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
        application.submit();
        return application;
    }

    @Transactional
    public LoanApplication assign(User officer, Long id) {
        LoanApplication application = findVisible(officer, id);
        application.assign(officer);
        return application;
    }

    // Approval and schedule creation run in one transaction: if saving the schedule fails,
    // the approval is rolled back too, so there is never an APPROVED loan without a schedule.
    @Transactional
    public LoanApplication approve(User officer, Long id) {
        LoanApplication application = findVisible(officer, id);
        application.approve(officer);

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
        application.reject(officer, reason);
        return application;
    }

    // Applicants can only see their own applications. Someone else's ID returns 404, not 403,
    // so the existence of the ID is not revealed.
    private LoanApplication findVisible(User user, Long id) {
        LoanApplication application = applicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ApplicationNotFoundException(id));
        if (user.getRole() == Role.APPLICANT && !application.isOwnedBy(user)) {
            throw new ApplicationNotFoundException(id);
        }
        return application;
    }
}
