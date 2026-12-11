# Design Specification — Course Waitlist

## 1. Scope and service boundary

The service supports one bounded workflow for a course offering:
- enroll a learner;
- place an eligible learner on a waitlist when capacity is full;
- drop an enrolled learner;
- promote the earliest eligible waitlisted learner when a seat opens.

It intentionally excludes catalog management, identity integration, payments, frontend, deployment, and multi-term registration.

## 2. Components

- `EnrollmentController`: REST boundary and request validation.
- `EnrollmentService`: coordinates enrollment and drop operations.
- `EligibilityService`: evaluates the learner's prerequisite flag.
- `InMemoryEnrollmentRepository`: stores one registration per offering/learner pair.
- `InMemoryOfferingRepository` and `InMemoryLearnerRepository`: store reference data.
- `OfferingLockManager`: supplies one JVM lock per offering.

The waitlist is represented by registrations in `WAITLISTED` state, ordered by immutable sequence number.

## 3. Data model

### CourseOffering
- `id`
- `name`
- `capacity`

### Learner
- `id`
- `name`
- `prerequisiteSatisfied`

### Registration
- `offeringId`
- `learnerId`
- `status`: `ENROLLED`, `WAITLISTED`, or `DROPPED`
- `waitlistSequence`: assigned on waitlist entry and never changed
- `createdAt`, `updatedAt`

The repository key is `(offeringId, learnerId)`, enforcing one registration record per learner per offering.

## 4. API

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/offerings/{offeringId}/enrollments` | Enroll or waitlist learner |
| DELETE | `/api/offerings/{offeringId}/enrollments/{learnerId}` | Drop enrollment and attempt promotion |
| GET | `/api/offerings/{offeringId}/enrollments` | List enrolled learners |
| GET | `/api/offerings/{offeringId}/waitlist` | List waitlisted learners |

POST body: `{"learnerId": 101}`.

Expected business outcomes are returned with an explicit result code in the response body. Unknown offering or learner identifiers return 404.

## 5. Business rules and assumptions

1. A learner may register only once per offering. A dropped registration remains as history and is terminal; re-registration is not supported in this bounded exercise.
2. Prerequisites are checked before either enrollment or waitlist entry.
3. A learner who is ineligible at promotion time is skipped and remains in the waitlist at the original sequence.
4. Promotion scans in ascending sequence and promotes the first currently eligible learner. It promotes at most one learner for the one seat released by a drop.
5. If no waitlisted learner is eligible, the seat remains vacant.
6. Duplicate enroll requests do not create a second record and return `ALREADY_REGISTERED`.
7. Dropping a waitlisted, already dropped, or unknown registration does not release capacity.
8. Capacity is a positive configured integer and enrolled count must never exceed it.

## 6. Invariants

- `0 <= enrolledCount <= offering.capacity`.
- At most one registration exists for `(offeringId, learnerId)`.
- Only prerequisite-eligible learners can be `ENROLLED`.
- Only prerequisite-eligible learners can newly enter `WAITLISTED`.
- Promotion preserves the relative sequence of all non-promoted waitlisted learners.
- A failed/duplicate drop does not alter capacity or other registrations.

## 7. Concurrency and consistency

Every state-changing operation acquires the same `ReentrantLock` for its offering. Enrollment's duplicate check, eligibility check, capacity check, and state update are therefore serialized with other enrollment/drop/promotion operations for that offering. Drop and promotion execute in the same critical section, preventing an intermediate state from being observed by another state-changing request.

The repositories use `ConcurrentHashMap` for safe storage access. The lock, rather than the concurrent map alone, protects multi-step business invariants.

This provides single-JVM coordination only. For a persistent multi-instance service, replace the in-memory repository with a relational database and perform the relevant operations in a transaction while locking the offering row (or use an equivalent concurrency-control design). `@Transactional` alone is not sufficient unless the isolation/locking strategy protects the capacity invariant.

## 8. Tradeoffs and limitations

- In-memory persistence keeps the implementation small and runnable but loses state on restart.
- The prerequisite flag is a minimal stand-in for a real prerequisite subsystem.
- The per-offering lock is easy to reason about and allows unrelated offerings to proceed concurrently.
- No lock eviction is implemented; for this small bounded exercise the number of offerings is expected to be limited.
