package com.ng.loan.application;

import com.ng.loan.product.LoanProduct;
import com.ng.loan.product.LoanProductRepository;
import com.ng.loan.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {

    private final LoanApplicationRepository applicationRepository;
    private final LoanProductRepository productRepository;

    public ApplicationService(LoanApplicationRepository applicationRepository,
                              LoanProductRepository productRepository) {
        this.applicationRepository = applicationRepository;
        this.productRepository = productRepository;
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
}
