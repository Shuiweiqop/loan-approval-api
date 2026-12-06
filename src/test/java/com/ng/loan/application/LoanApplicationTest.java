package com.ng.loan.application;

import com.ng.loan.user.Role;
import com.ng.loan.user.User;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoanApplicationTest {

    private final User applicant = userWithId(1L, "ali@example.com", Role.APPLICANT);
    private final User officer = userWithId(10L, "officer@example.com", Role.OFFICER);
    private final User otherOfficer = userWithId(11L, "other@example.com", Role.OFFICER);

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

        assertThatThrownBy(() -> app.approve(officer))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void approve_byAssignedOfficer_changesStatusToApproved() {
        LoanApplication app = underReview();

        app.approve(officer);

        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
    }

    @Test
    void approve_byAnotherOfficer_isForbidden() {
        LoanApplication app = underReview();

        assertThatThrownBy(() -> app.approve(otherOfficer))
                .isInstanceOf(NotAssignedOfficerException.class);
        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.UNDER_REVIEW);
    }

    @Test
    void reject_recordsReason() {
        LoanApplication app = underReview();

        app.reject(officer, "Income too low");

        assertThat(app.getStatus()).isEqualTo(ApplicationStatus.REJECTED);
        assertThat(app.getRejectionReason()).isEqualTo("Income too low");
    }

    @Test
    void approvedApplication_cannotBeRejected() {
        LoanApplication app = underReview();
        app.approve(officer);

        assertThatThrownBy(() -> app.reject(officer, "Changed my mind"))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void isOwnedBy_comparesApplicantId() {
        LoanApplication app = newDraft();

        assertThat(app.isOwnedBy(applicant)).isTrue();
        assertThat(app.isOwnedBy(officer)).isFalse();
    }

    private LoanApplication underReview() {
        LoanApplication app = newDraft();
        app.submit();
        app.assign(officer);
        return app;
    }

    // User has no public id setter (the database assigns it), so tests set it with reflection.
    private static User userWithId(Long id, String email, Role role) {
        User user = new User(email, "hashed", role);
        try {
            Field field = User.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return user;
    }
}
