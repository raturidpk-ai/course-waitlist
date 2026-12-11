package com.assessment.waitlist.dto;

import com.assessment.waitlist.model.OperationCode;

public record OperationResponse(OperationCode code, String message, Long learnerId, Long promotedLearnerId) {}
