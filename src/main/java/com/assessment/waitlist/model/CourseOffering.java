package com.assessment.waitlist.model;

public record CourseOffering(Long id, String name, int capacity) {
    public CourseOffering {
        if (id == null || id <= 0) throw new IllegalArgumentException("Offering id must be positive");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Offering name is required");
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be positive");
    }
}
