package com.ng.loan.application;

public class NotAssignedOfficerException extends RuntimeException {

    public NotAssignedOfficerException() {
        super("Only the assigned officer can decide on this application");
    }
}
