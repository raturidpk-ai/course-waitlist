package com.assessment.waitlist.service;

import com.assessment.waitlist.dto.OperationResponse;
import com.assessment.waitlist.model.*;
import com.assessment.waitlist.repository.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class EnrollmentService {
    private final InMemoryOfferingRepository offerings;
    private final InMemoryLearnerRepository learners;
    private final InMemoryRegistrationRepository registrations;
    private final EligibilityService eligibility;
    private final OfferingLockManager locks;
    private final AtomicLong waitlistSequence = new AtomicLong(0);

    public EnrollmentService(InMemoryOfferingRepository offerings,
                             InMemoryLearnerRepository learners,
                             InMemoryRegistrationRepository registrations,
                             EligibilityService eligibility,
                             OfferingLockManager locks) {
        this.offerings = offerings;
        this.learners = learners;
        this.registrations = registrations;
        this.eligibility = eligibility;
        this.locks = locks;
    }

    public OperationResponse enroll(Long offeringId, Long learnerId) {
        ReentrantLock lock = locks.lockFor(offeringId);
        lock.lock();
        try {
            CourseOffering offering = offerings.getRequired(offeringId);
            Learner learner = learners.getRequired(learnerId);

            if (registrations.find(offeringId, learnerId).isPresent()) {
                return response(OperationCode.ALREADY_REGISTERED,
                        "Learner already has a registration for this offering.", learnerId, null);
            }
            if (!eligibility.isEligible(learner)) {
                return response(OperationCode.PREREQUISITE_FAILED,
                        "Learner does not satisfy the prerequisite.", learnerId, null);
            }

            RegistrationStatus status = registrations.countEnrolled(offeringId) < offering.capacity()
                    ? RegistrationStatus.ENROLLED : RegistrationStatus.WAITLISTED;
            long sequence = status == RegistrationStatus.WAITLISTED ? waitlistSequence.incrementAndGet() : 0L;
            registrations.save(new Registration(offeringId, learnerId, status, sequence, Instant.now(), Instant.now()));

            if (status == RegistrationStatus.ENROLLED) {
                return response(OperationCode.ENROLLED, "Learner enrolled successfully.", learnerId, null);
            }
            return response(OperationCode.WAITLISTED, "Course is full; learner added to the waitlist.", learnerId, null);
        } finally {
            lock.unlock();
        }
    }

    public OperationResponse drop(Long offeringId, Long learnerId) {
        ReentrantLock lock = locks.lockFor(offeringId);
        lock.lock();
        try {
            offerings.getRequired(offeringId);
            learners.getRequired(learnerId);
            Registration registration = registrations.find(offeringId, learnerId).orElse(null);
            if (registration == null) {
                return response(OperationCode.NOT_ENROLLED, "No registration exists for this learner.", learnerId, null);
            }
            if (registration.status() != RegistrationStatus.ENROLLED) {
                return response(OperationCode.INVALID_DROP,
                        "Only an enrolled learner can be dropped; current status is " + registration.status() + ".",
                        learnerId, null);
            }

            registrations.save(registration.withStatus(RegistrationStatus.DROPPED));
            Long promotedLearnerId = promoteNextEligible(offeringId);
            return response(OperationCode.DROPPED, "Enrollment dropped.",
                    learnerId, promotedLearnerId);
        } finally {
            lock.unlock();
        }
    }

    private Long promoteNextEligible(Long offeringId) {
        List<Registration> waiting = registrations.findByStatus(offeringId, RegistrationStatus.WAITLISTED);
        for (Registration candidate : waiting) {
            Learner learner = learners.getRequired(candidate.learnerId());
            if (eligibility.isEligible(learner)) {
                registrations.save(candidate.withStatus(RegistrationStatus.ENROLLED));
                return candidate.learnerId();
            }
            // Ineligible entries are intentionally retained at their original sequence.
        }
        return null;
    }

    public List<Registration> enrolled(Long offeringId) {
        offerings.getRequired(offeringId);
        return registrations.findByStatus(offeringId, RegistrationStatus.ENROLLED);
    }

    public List<Registration> waitlist(Long offeringId) {
        offerings.getRequired(offeringId);
        return registrations.findByStatus(offeringId, RegistrationStatus.WAITLISTED);
    }

    private OperationResponse response(OperationCode code, String message, Long learnerId, Long promotedId) {
        return new OperationResponse(code, message, learnerId, promotedId);
    }
}
