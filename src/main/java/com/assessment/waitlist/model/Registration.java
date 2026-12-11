package com.assessment.waitlist.model;

import java.time.Instant;

public record Registration(
        Long offeringId,
        Long learnerId,
        RegistrationStatus status,
        long waitlistSequence,
        Instant createdAt,
        Instant updatedAt) {

    public Registration withStatus(RegistrationStatus newStatus) {
        return new Registration(offeringId, learnerId, newStatus, waitlistSequence, createdAt, Instant.now());
    }
}
