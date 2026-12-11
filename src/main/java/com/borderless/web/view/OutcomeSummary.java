package com.borderless.web.view;

import java.util.List;

/** How many results fell into each outcome. Shown above a list of assessments. */
public record OutcomeSummary(long eligible, long conditional, long ineligible) {

    public static OutcomeSummary of(List<AssessmentView> assessments) {
        return new OutcomeSummary(
                count(assessments, Outcome.ELIGIBLE),
                count(assessments, Outcome.CONDITIONAL),
                count(assessments, Outcome.INELIGIBLE));
    }

    public long total() {
        return eligible + conditional + ineligible;
    }

    private static long count(List<AssessmentView> assessments, Outcome outcome) {
        return assessments.stream().filter(assessment -> assessment.outcome() == outcome).count();
    }
}
