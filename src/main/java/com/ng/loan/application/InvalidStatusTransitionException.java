package com.ng.loan.application;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(ApplicationStatus from, ApplicationStatus to) {
        super("Cannot change status from " + from + " to " + to);
    }
}
