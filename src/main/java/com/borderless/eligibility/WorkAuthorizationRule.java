package com.borderless.eligibility;

import java.util.Locale;

public final class WorkAuthorizationRule extends AbstractEligibilityRule {
    public WorkAuthorizationRule() {
        super("Work authorization");
    }

    @Override
    public EligibilityResult evaluate(Candidate candidate, JobOpportunity job) {
        String country = job.getCountry();
        String countryLabel = country.toUpperCase(Locale.ROOT);
        if (candidate.getWorkRights().contains(country)) {
            return result(Status.ELIGIBLE, "Existing work rights are recorded for " + countryLabel + ".");
        }
        if (candidate.getVisaPathways().contains(country)) {
            return result(Status.CONDITIONAL,
                    "A visa pathway is recorded for " + countryLabel + ". Visa approval is required.");
        }
        return result(Status.INELIGIBLE,
                "No existing work rights or visa pathway are recorded for " + countryLabel + ".");
    }
}
