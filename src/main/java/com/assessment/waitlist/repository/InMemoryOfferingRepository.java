package com.assessment.waitlist.repository;

import com.assessment.waitlist.model.CourseOffering;
import com.assessment.waitlist.exception.ResourceNotFoundException;
import org.springframework.stereotype.Repository;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

@Repository
public class InMemoryOfferingRepository {
    private final Map<Long, CourseOffering> data = new ConcurrentHashMap<>();
    public void save(CourseOffering offering) { data.put(offering.id(), offering); }
    public CourseOffering getRequired(Long id) {
        CourseOffering value = data.get(id);
        if (value == null) throw new ResourceNotFoundException("Offering " + id + " was not found");
        return value;
    }
}
