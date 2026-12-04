package com.borderless.eligibility;

import java.util.List;

public final class QualificationRule extends AbstractEligibilityRule {
    public QualificationRule() {
        super("Qualifications");
    }

    @Override
    public EligibilityResult evaluate(Candidate candidate, JobOpportunity job) {
        List<String> missingSkills = job.getRequiredSkills().stream()
                .filter(skill -> !candidate.getSkills().contains(skill))
                .sorted()
                .toList();
        if (missingSkills.isEmpty()) {
            return result(Status.ELIGIBLE, "The candidate meets the job's skill requirements.");
        }
        return result(Status.INELIGIBLE, "Missing required skills: " + String.join(", ", missingSkills) + ".");
    }
}
