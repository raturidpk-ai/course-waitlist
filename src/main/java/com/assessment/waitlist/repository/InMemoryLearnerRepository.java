package com.assessment.waitlist.repository;

import com.assessment.waitlist.model.Learner;
import com.assessment.waitlist.exception.ResourceNotFoundException;
import org.springframework.stereotype.Repository;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

@Repository
public class InMemoryLearnerRepository {
    private final Map<Long, Learner> data = new ConcurrentHashMap<>();
    public void save(Learner learner) { data.put(learner.id(), learner); }
    public Learner getRequired(Long id) {
        Learner value = data.get(id);
        if (value == null) throw new ResourceNotFoundException("Learner " + id + " was not found");
        return value;
    }
}
