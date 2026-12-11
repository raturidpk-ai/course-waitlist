package com.assessment.waitlist.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EnrollRequest(@NotNull @Positive Long learnerId) {}
