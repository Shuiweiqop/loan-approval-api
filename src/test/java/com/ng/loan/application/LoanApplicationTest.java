package com.ng.loan.application;

import com.ng.loan.user.Role;
import com.ng.loan.user.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoanApplicationTest {

    private final User applicant = new User("ali@example.com", "hashed", Role.APPLICANT);
    private final User officer = new User("officer@example.com", "hashed", Role.OFFICER);

    private LoanApplication newDraft() {
        return new LoanApplication(applicant, null, new BigDecimal("10000.00"), 24);
    }

    @Test
    void submit_changesDraftToSubmitted() {
        LoanApplication app = newDraft();

        app.submit();

        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(app.getSubmittedAt()).isNotNull();
    }

    @Test
    void assign_changesSubmittedToUnderReview() {
        LoanApplication app = newDraft();
        app.submit();

        app.assign(officer);

        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.UNDER_REVIEW);
        assertThat(app.getOfficer()).isEqualTo(officer);
    }

    @Test
    void approve_failsWhenStillDraft() {
        LoanApplication app = newDraft();

        assertThatThrownBy(() -> app.approve())
                .isInstanceOf(InvalidStatusTransitionException.class);
    }
}
