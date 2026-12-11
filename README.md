# Course Waitlist — AI-Assisted Engineering Assessment

A deliberately bounded Spring Boot service implementing enrollment, dropping, and FIFO promotion for a single course offering. It uses an in-memory store because the assessment permits this when no starter project is supplied.

## Requirements

- Java 17+
- Maven 3.9+
- No external database or infrastructure

## Run

```bash
mvn clean test
mvn spring-boot:run
```

The application starts on `http://localhost:8080`.

## Seed data

The application creates one example offering and four learners at startup:

- Offering `1`: "Distributed Systems", capacity `2`
- Learners `101` and `102`: prerequisites satisfied
- Learner `103`: prerequisite not satisfied
- Learner `104`: prerequisites satisfied

## API examples

Enroll learner 101:

```bash
curl -X POST http://localhost:8080/api/offerings/1/enrollments \
  -H "Content-Type: application/json" -d '{"learnerId":101}'
```

Enroll learner 102 (fills the course):

```bash
curl -X POST http://localhost:8080/api/offerings/1/enrollments \
  -H "Content-Type: application/json" -d '{"learnerId":102}'
```

Enroll learner 104 (waitlisted):

```bash
curl -X POST http://localhost:8080/api/offerings/1/enrollments \
  -H "Content-Type: application/json" -d '{"learnerId":104}'
```

Drop learner 101 and promote the earliest eligible waitlisted learner:

```bash
curl -X DELETE http://localhost:8080/api/offerings/1/enrollments/101
```

Inspect enrolled learners and waitlist:

```bash
curl http://localhost:8080/api/offerings/1/enrollments
curl http://localhost:8080/api/offerings/1/waitlist
```

## Business assumptions

1. A learner has at most one registration record per offering. A dropped registration is terminal; a learner cannot re-register for that offering.
2. Learners must satisfy the prerequisite before either enrollment or waitlist entry.
3. If a waitlisted learner becomes ineligible before promotion, they are skipped but retained at their original sequence. A later promotion attempt can reconsider them.
4. FIFO means the earliest eligible waitlisted learner, ordered by immutable `waitlistSequence`.
5. A drop and any resulting promotion are one critical section under the offering lock.
6. This is a single-process demonstration. Data is lost on restart; locks do not coordinate multiple application instances.

## Design notes

All state-changing operations for an offering acquire the same `ReentrantLock`. This prevents two requests in this JVM from both claiming the last seat and keeps drop-plus-promotion consistent. The in-memory repository uses concurrent maps for safe basic storage access; the offering lock protects multi-step business invariants.

The service returns explicit result codes rather than using exceptions for expected business outcomes. Invalid identifiers are handled as HTTP 404, malformed request bodies as HTTP 400.

## Limitations / follow-up risks

- In-memory state is not durable and is not shared across application instances.
- A production multi-instance implementation should use a database transaction plus an offering-row lock (for example, `SELECT ... FOR UPDATE`) or another distributed coordination strategy.
- The sample prerequisite flag is intentionally simplified. A real system would model prerequisite completion and its source of truth.
- No authentication, authorization, course catalog, frontend, payments, or deployment is included because those are outside the assessment scope.
