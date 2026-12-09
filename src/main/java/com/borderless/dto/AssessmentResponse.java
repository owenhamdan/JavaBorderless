package com.borderless.dto;

import com.borderless.eligibility.Status;
import com.borderless.service.Assessment;

import java.util.List;

/**
 * JSON view of an assessment. Status is ELIGIBLE, CONDITIONAL or INELIGIBLE.
 * Reasons has one line per rule, in the order the engine ran them.
 */
public record AssessmentResponse(
        Long candidateId,
        String candidateName,
        Long jobId,
        String jobTitle,
        String employer,
        String country,
        Status status,
        List<String> reasons) {

    public static AssessmentResponse from(Assessment assessment) {
        return new AssessmentResponse(
                assessment.candidate().getId(),
                assessment.candidate().getFullName(),
                assessment.job().getId(),
                assessment.job().getTitle(),
                assessment.job().getEmployer(),
                assessment.job().getCountry(),
                assessment.result().getStatus(),
                assessment.result().getReasons());
    }
}
