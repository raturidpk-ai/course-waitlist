package com.assessment.waitlist.controller;

import com.assessment.waitlist.dto.EnrollRequest;
import com.assessment.waitlist.dto.OperationResponse;
import com.assessment.waitlist.model.Registration;
import com.assessment.waitlist.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/offerings/{offeringId}")
public class EnrollmentController {
    private final EnrollmentService service;

    public EnrollmentController(EnrollmentService service) { this.service = service; }

    @PostMapping("/enrollments")
    public OperationResponse enroll(@PathVariable Long offeringId, @Valid @RequestBody EnrollRequest request) {
        return service.enroll(offeringId, request.learnerId());
    }

    @DeleteMapping("/enrollments/{learnerId}")
    public OperationResponse drop(@PathVariable Long offeringId, @PathVariable Long learnerId) {
        return service.drop(offeringId, learnerId);
    }

    @GetMapping("/enrollments")
    public List<Registration> enrolled(@PathVariable Long offeringId) {
        return service.enrolled(offeringId);
    }

    @GetMapping("/waitlist")
    public List<Registration> waitlist(@PathVariable Long offeringId) {
        return service.waitlist(offeringId);
    }
}
