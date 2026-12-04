package com.borderless.eligibility;

@FunctionalInterface
public interface EligibilityRule {
    EligibilityResult evaluate(Candidate candidate, JobOpportunity job);
}
