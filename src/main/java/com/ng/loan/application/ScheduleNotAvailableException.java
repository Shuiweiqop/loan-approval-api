package com.ng.loan.application;

public class ScheduleNotAvailableException extends RuntimeException {

    public ScheduleNotAvailableException(Long id, ApplicationStatus status) {
        super("Repayment schedule is only available for approved applications. Application "
                + id + " is " + status);
    }
}
