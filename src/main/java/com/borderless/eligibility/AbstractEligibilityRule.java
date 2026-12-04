package com.borderless.eligibility;

import java.util.List;

public abstract class AbstractEligibilityRule implements EligibilityRule {
    protected final String name;

    protected AbstractEligibilityRule(String name) {
        this.name = name;
    }

    @Override
    public abstract EligibilityResult evaluate(Candidate candidate, JobOpportunity job);

    protected final EligibilityResult result(Status status, String reason) {
        return new EligibilityResult(status, List.of(name + ": " + reason));
    }
}
