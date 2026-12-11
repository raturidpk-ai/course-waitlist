package com.assessment.waitlist.repository;

import com.assessment.waitlist.model.Registration;
import com.assessment.waitlist.model.RegistrationStatus;
import org.springframework.stereotype.Repository;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class InMemoryRegistrationRepository {
    private record Key(Long offeringId, Long learnerId) {}
    private final ConcurrentMap<Key, Registration> data = new ConcurrentHashMap<>();

    public Optional<Registration> find(Long offeringId, Long learnerId) {
        return Optional.ofNullable(data.get(new Key(offeringId, learnerId)));
    }

    public void save(Registration registration) {
        data.put(new Key(registration.offeringId(), registration.learnerId()), registration);
    }

    public long countEnrolled(Long offeringId) {
        return data.values().stream()
                .filter(r -> r.offeringId().equals(offeringId) && r.status() == RegistrationStatus.ENROLLED)
                .count();
    }

    public List<Registration> findByStatus(Long offeringId, RegistrationStatus status) {
        return data.values().stream()
                .filter(r -> r.offeringId().equals(offeringId) && r.status() == status)
                .sorted(Comparator.comparingLong(Registration::waitlistSequence))
                .toList();
    }
}
