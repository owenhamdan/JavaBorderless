package com.borderless.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** JSON body for POST /api/assessments: which candidate and which job to check. */
public record AssessmentRequest(
        @NotNull @Positive Long candidateId,
        @NotNull @Positive Long jobId) {
}
