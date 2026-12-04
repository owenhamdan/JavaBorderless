package com.borderless.eligibility;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class EligibilityEngine {
    private final List<EligibilityRule> rules;

    public EligibilityEngine() {
        this(List.of(new WorkAuthorizationRule(), new SponsorshipRule(), new QualificationRule()));
    }

    public EligibilityEngine(List<EligibilityRule> rules) {
        this.rules = List.copyOf(rules);
        if (this.rules.isEmpty()) {
            throw new IllegalArgumentException("At least one eligibility rule is required");
        }
    }

    public EligibilityResult assess(Candidate candidate, JobOpportunity job) {
        Objects.requireNonNull(candidate, "candidate");
        Objects.requireNonNull(job, "job");

        Status status = Status.ELIGIBLE;
        List<String> reasons = new ArrayList<>();
        for (EligibilityRule rule : rules) {
            EligibilityResult result = rule.evaluate(candidate, job);
            if (result.getStatus() == Status.INELIGIBLE
                    || (result.getStatus() == Status.CONDITIONAL && status == Status.ELIGIBLE)) {
                status = result.getStatus();
            }
            reasons.addAll(result.getReasons());
        }
        return new EligibilityResult(status, reasons);
    }
}
