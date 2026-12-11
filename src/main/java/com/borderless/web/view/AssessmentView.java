package com.borderless.web.view;

import com.borderless.dto.AssessmentResponse;

import java.util.Comparator;
import java.util.List;

/**
 * One assessment, ready for a page. It is built from {@link AssessmentResponse}, the same
 * object the REST API returns as JSON, so the pages and the API always tell the same story.
 */
public record AssessmentView(
        Long candidateId,
        String candidateName,
        Long jobId,
        String jobTitle,
        String employer,
        String country,
        Outcome outcome,
        List<ReasonView> reasons) {

    public static AssessmentView from(AssessmentResponse response) {
        return new AssessmentView(
                response.candidateId(),
                response.candidateName(),
                response.jobId(),
                response.jobTitle(),
                response.employer(),
                response.country(),
                Outcome.of(response.status()),
                response.reasons().stream().map(ReasonView::parse).toList());
    }

    /**
     * Converts a list of assessments and puts the best outcomes first.
     * Results with the same outcome keep the order they arrived in.
     */
    public static List<AssessmentView> bestFirst(List<AssessmentResponse> responses) {
        return responses.stream()
                .map(AssessmentView::from)
                .sorted(Comparator.comparing(AssessmentView::outcome))
                .toList();
    }
}
