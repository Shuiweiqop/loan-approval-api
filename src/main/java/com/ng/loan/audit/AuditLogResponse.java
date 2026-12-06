package com.ng.loan.audit;

import com.ng.loan.application.ApplicationStatus;
import com.ng.loan.user.Role;

import java.time.Instant;

public record AuditLogResponse(
        ApplicationStatus fromStatus,
        ApplicationStatus toStatus,
        String actorEmail,
        Role actorRole,
        String note,
        Instant createdAt
) {

    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(
                log.getFromStatus(),
                log.getToStatus(),
                log.getActor().getEmail(),
                log.getActor().getRole(),
                log.getNote(),
                log.getCreatedAt()
        );
    }
}
