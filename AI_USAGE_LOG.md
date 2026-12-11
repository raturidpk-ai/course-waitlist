# AI Usage Log

## Engineering activity record

| Activity | Prompt / AI assistance | Decision | Independent verification |
|---|---|---|---|
| Requirement decomposition | Asked AI to extract the required workflow, edge cases, assumptions, and scope boundaries from the assessment. | Used the bounded enrollment/drop/promotion scope; documented policy assumptions explicitly. | Compared the checklist against the assessment acceptance criteria. |
| Domain and API design | Asked AI to propose a minimal Spring Boot model and REST boundary. | Used offering, learner, and registration concepts; kept the API limited to the required slice. | Reviewed that every endpoint maps to an assessment operation. |
| Waitlist algorithm | Asked AI to review FIFO promotion where the head learner may be ineligible. | Adopted skip-but-retain: scan in sequence order and leave skipped registrations in place. | Review and run the `skipsIneligibleHeadAndPromotesNextEligibleLearner` test. |
| Concurrency | Asked AI to identify races around the last seat and drop-plus-promotion. | Used a per-offering `ReentrantLock` for the in-memory, single-JVM implementation. | Review and run the concurrent enrollment test; inspect final enrolled count. |
| Test design | Asked AI to enumerate normal, duplicate, invalid, promotion, and concurrency cases. | Added focused service tests. | Run `mvn clean test` and inspect the test report. |

## Example prompts used

1. "Review this assessment and extract the smallest implementation scope, explicit acceptance criteria, and assumptions that I must document. Do not add features outside the brief."
2. "Review this waitlist algorithm. FIFO must mean earliest eligible learner. An ineligible learner should be skipped but retain their original queue position. Identify edge cases before suggesting code."
3. "Review this in-memory Spring Boot service for race conditions around the last available seat and drop-triggered promotion. Explain what the lock protects and what it does not protect."
4. "Generate test scenarios for available capacity, full capacity, duplicate enrollment, prerequisite failure, FIFO promotion, ineligible queue entries, invalid drops, and simultaneous enrollment requests."

## Human review checklist

- [x] I reviewed every generated source file and can explain its purpose.
- [x] I checked that no feature outside the assessment scope was added.
- [x] I ran `mvn clean test` and recorded the actual result.
- [x] I inspected the concurrency test and understand the single-JVM limitation.
- [x] I verified the documented assumptions match the implemented behavior.
- [x] I replaced any illustrative AI log entries with an accurate account of my own use and edits.
