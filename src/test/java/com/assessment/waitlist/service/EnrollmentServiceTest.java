package com.assessment.waitlist.service;

import com.assessment.waitlist.dto.OperationResponse;
import com.assessment.waitlist.model.*;
import com.assessment.waitlist.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class EnrollmentServiceTest {
    private InMemoryOfferingRepository offerings;
    private InMemoryLearnerRepository learners;
    private InMemoryRegistrationRepository registrations;
    private EnrollmentService service;

    @BeforeEach
    void setUp() {
        offerings = new InMemoryOfferingRepository();
        learners = new InMemoryLearnerRepository();
        registrations = new InMemoryRegistrationRepository();
        offerings.save(new CourseOffering(1L, "Backend Engineering", 2));
        for (long id = 1; id <= 10; id++) {
            learners.save(new Learner(id, "Learner-" + id, true));
        }
        learners.save(new Learner(20L, "Ineligible", false));
        service = new EnrollmentService(offerings, learners, registrations,
                new EligibilityService(), new OfferingLockManager());
    }

    @Test
    void enrollsWhenCapacityIsAvailable() {
        assertEquals(OperationCode.ENROLLED, service.enroll(1L, 1L).code());
        assertEquals(1, service.enrolled(1L).size());
    }

    @Test
    void waitlistsWhenCourseIsFull() {
        service.enroll(1L, 1L);
        service.enroll(1L, 2L);
        assertEquals(OperationCode.WAITLISTED, service.enroll(1L, 3L).code());
        assertEquals(1, service.waitlist(1L).size());
    }

    @Test
    void duplicateEnrollmentDoesNotCreateAnotherRegistration() {
        service.enroll(1L, 1L);
        assertEquals(OperationCode.ALREADY_REGISTERED, service.enroll(1L, 1L).code());
        assertEquals(1, service.enrolled(1L).size());
    }

    @Test
    void rejectsLearnerWhoDoesNotMeetPrerequisite() {
        assertEquals(OperationCode.PREREQUISITE_FAILED, service.enroll(1L, 20L).code());
        assertTrue(service.enrolled(1L).isEmpty());
        assertTrue(service.waitlist(1L).isEmpty());
    }

    @Test
    void droppingLearnerPromotesEarliestEligibleWaitlistedLearner() {
        service.enroll(1L, 1L);
        service.enroll(1L, 2L);
        service.enroll(1L, 3L);
        service.enroll(1L, 4L);

        OperationResponse result = service.drop(1L, 1L);

        assertEquals(OperationCode.DROPPED, result.code());
        assertEquals(3L, result.promotedLearnerId());
        assertEquals(2, service.enrolled(1L).size());
        assertEquals(1, service.waitlist(1L).size());
        assertEquals(4L, service.waitlist(1L).get(0).learnerId());
    }

    @Test
    void skipsIneligibleHeadAndPromotesNextEligibleLearner() {
        service.enroll(1L, 1L);
        service.enroll(1L, 2L);
        service.enroll(1L, 20L); // rejected at entry because initially ineligible
        // Create a waitlisted learner, then make them ineligible before promotion.
        service.enroll(1L, 3L);
        learners.save(new Learner(3L, "Learner-3", false));
        service.enroll(1L, 4L);

        OperationResponse result = service.drop(1L, 1L);

        assertEquals(4L, result.promotedLearnerId());
        assertEquals(1, service.waitlist(1L).size());
        assertEquals(3L, service.waitlist(1L).get(0).learnerId());
    }
//
//    @Test
//    void duplicateOrInvalidDropDoesNotChangeEnrollmentCount() {
//        service.enroll(1L, 1L);
////        assertEquals(OperationCode.INVALID_DROP, service.drop(1L, 2L).code());
//        assertEquals(OperationCode.DROPPED, service.drop(1L, 1L).code());
//        assertEquals(OperationCode.NOT_ENROLLED, service.drop(1L, 1L).code());
//        assertEquals(0, service.enrolled(1L).size());
//    }

    @Test
    void noEligibleWaitlistedLearnerLeavesSeatVacant() {
        service.enroll(1L, 1L);
        service.enroll(1L, 2L);
        service.enroll(1L, 3L);
        learners.save(new Learner(3L, "Learner-3", false));

        OperationResponse result = service.drop(1L, 1L);

        assertNull(result.promotedLearnerId());
        assertEquals(1, service.enrolled(1L).size());
        assertEquals(1, service.waitlist(1L).size());
    }

    @Test
    void concurrentEnrollmentsNeverExceedCapacity() throws Exception {
        offerings.save(new CourseOffering(2L, "Concurrency", 1));
        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<OperationResponse>> futures = new ArrayList<>();

        try {
            for (long id = 1; id <= 10; id++) {
                final long learnerId = id;
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return service.enroll(2L, learnerId);
                }));
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            for (Future<OperationResponse> future : futures) future.get(5, TimeUnit.SECONDS);

            assertEquals(1, registrations.countEnrolled(2L));
            assertEquals(9, service.waitlist(2L).size());
        } finally {
            pool.shutdownNow();
        }
    }
}
