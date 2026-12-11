package com.borderless.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class OutcomeSummaryTest {

    @Test
    void of_countsEachOutcome() {
        // Arrange
        List<AssessmentView> assessments = List.of(
                view(Outcome.ELIGIBLE), view(Outcome.INELIGIBLE), view(Outcome.INELIGIBLE),
                view(Outcome.CONDITIONAL), view(Outcome.INELIGIBLE));

        // Act
        OutcomeSummary summary = OutcomeSummary.of(assessments);

        // Assert
        assertEquals(new OutcomeSummary(1, 1, 3), summary);
        assertEquals(5, summary.total());
    }

    @Test
    void of_isAllZero_whenThereAreNoAssessments() {
        OutcomeSummary summary = OutcomeSummary.of(List.of());

        assertEquals(new OutcomeSummary(0, 0, 0), summary);
        assertEquals(0, summary.total());
    }

    private static AssessmentView view(Outcome outcome) {
        return new AssessmentView(1L, "Lucia Martin", 1L, "Job", "Employer", "ES", outcome, List.of());
    }
}
