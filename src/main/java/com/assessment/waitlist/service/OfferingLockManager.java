package com.assessment.waitlist.service;

import org.springframework.stereotype.Component;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Component
public class OfferingLockManager {
    private final ConcurrentHashMap<Long, ReentrantLock> locks = new ConcurrentHashMap<>();
    public ReentrantLock lockFor(Long offeringId) {
        return locks.computeIfAbsent(offeringId, ignored -> new ReentrantLock());
    }
}
