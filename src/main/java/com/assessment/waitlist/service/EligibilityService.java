package com.assessment.waitlist.service;

import com.assessment.waitlist.model.Learner;
import org.springframework.stereotype.Service;

@Service
public class EligibilityService {
    public boolean isEligible(Learner learner) {
        return learner.prerequisiteSatisfied();
    }
}
