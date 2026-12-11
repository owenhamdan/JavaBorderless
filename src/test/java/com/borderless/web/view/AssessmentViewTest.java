package com.borderless.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.borderless.dto.AssessmentResponse;
import com.borderless.eligibility.Status;
import java.util.List;
import org.junit.jupiter.api.Test;

class AssessmentViewTest {

    @Test
    void from_copiesTheApiResponseAndPreparesItForThePage() {
        // Arrange
        AssessmentResponse response = new AssessmentResponse(2L, "Diego Ramirez", 1L, "Junior Java Developer",
                "Retiro Software", "ES", Status.CONDITIONAL, List.of(
                "Work authorization: A visa pathway is recorded for ES. Visa approval is required.",
                "Sponsorship: The employer offers sponsorship for this job."));

        // Act
        AssessmentView view = AssessmentView.from(response);

        // Assert
        assertEquals(2L, view.candidateId());
        assertEquals("Diego Ramirez", view.candidateName());
        assertEquals(1L, view.jobId());
        assertEquals("Junior Java Developer", view.jobTitle());
        assertEquals("Retiro Software", view.employer());
        assertEquals("ES", view.country());
        assertEquals(Outcome.CONDITIONAL, view.outcome());
        assertEquals(List.of(
                new ReasonView("Work authorization", "A visa pathway is recorded for ES. Visa approval is required."),
                new ReasonView("Sponsorship", "The employer offers sponsorship for this job.")), view.reasons());
    }

    @Test
    void bestFirst_putsEligibleThenConditionalThenIneligible() {
        // Arrange
        List<AssessmentResponse> responses = List.of(
                response(1L, Status.INELIGIBLE),
                response(2L, Status.CONDITIONAL),
                response(3L, Status.ELIGIBLE));

        // Act
        List<AssessmentView> views = AssessmentView.bestFirst(responses);

        // Assert
        assertEquals(List.of(Outcome.ELIGIBLE, Outcome.CONDITIONAL, Outcome.INELIGIBLE),
                views.stream().map(AssessmentView::outcome).toList());
    }

    @Test
    void bestFirst_keepsTheOriginalOrderWithinOneOutcome() {
        // Arrange
        List<AssessmentResponse> responses = List.of(
                response(1L, Status.INELIGIBLE),
                response(2L, Status.ELIGIBLE),
                response(3L, Status.INELIGIBLE),
                response(4L, Status.ELIGIBLE));

        // Act
        List<AssessmentView> views = AssessmentView.bestFirst(responses);

        // Assert
        assertEquals(List.of(2L, 4L, 1L, 3L), views.stream().map(AssessmentView::jobId).toList());
    }

    @Test
    void bestFirst_returnsNothing_whenThereIsNothingToShow() {
        assertTrue(AssessmentView.bestFirst(List.of()).isEmpty());
    }

    private static AssessmentResponse response(Long jobId, Status status) {
        return new AssessmentResponse(1L, "Lucia Martin", jobId, "Job " + jobId, "Employer", "ES",
                status, List.of("Rule: reason."));
    }
}
