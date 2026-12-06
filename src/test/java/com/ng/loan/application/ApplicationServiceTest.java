package com.ng.loan.application;

import com.ng.loan.audit.AuditLog;
import com.ng.loan.audit.AuditLogRepository;
import com.ng.loan.product.LoanProduct;
import com.ng.loan.product.LoanProductRepository;
import com.ng.loan.repayment.RepaymentCalculator;
import com.ng.loan.repayment.RepaymentInstallmentRepository;
import com.ng.loan.user.Role;
import com.ng.loan.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private LoanApplicationRepository applicationRepository;

    @Mock
    private LoanProductRepository productRepository;

    @Mock
    private RepaymentInstallmentRepository installmentRepository;

    @Mock
    private RepaymentCalculator repaymentCalculator;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private ApplicationService service;

    private final User applicant = new User("ali@example.com", "hashed", Role.APPLICANT);
    private LoanProduct product;

    @BeforeEach
    void setUp() {
        product = mock(LoanProduct.class);
        lenient().when(product.getMinAmount()).thenReturn(new BigDecimal("5000.00"));
        lenient().when(product.getMaxAmount()).thenReturn(new BigDecimal("100000.00"));
        lenient().when(product.getMinTenureMonths()).thenReturn(12);
        lenient().when(product.getMaxTenureMonths()).thenReturn(60);
    }

    @Test
    void createDraft_savesDraft_whenWithinLimits() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(applicationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LoanApplication result = service.createDraft(applicant,
                new CreateApplicationRequest(1L, new BigDecimal("20000"), 24));

        assertThat(result.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void createDraft_throws_whenAmountAboveMax() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> service.createDraft(applicant,
                new CreateApplicationRequest(1L, new BigDecimal("200000"), 24)))
                .isInstanceOf(InvalidApplicationException.class);

        verify(applicationRepository, never()).save(any());
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void createDraft_throws_whenProductNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createDraft(applicant,
                new CreateApplicationRequest(99L, new BigDecimal("20000"), 24)))
                .isInstanceOf(InvalidApplicationException.class);
    }

    @Test
    void get_returns404_forApplicant_whenNotOwner_withoutLoadingTheRow() {
        when(applicationRepository.findWithDetailsByIdAndApplicantId(99L, applicant.getId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(applicant, 99L))
                .isInstanceOf(ApplicationNotFoundException.class);

        verify(applicationRepository, never()).findWithDetailsById(any());
    }
}
