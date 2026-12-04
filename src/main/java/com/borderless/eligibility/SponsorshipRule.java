package com.borderless.eligibility;

public final class SponsorshipRule extends AbstractEligibilityRule {
    public SponsorshipRule() {
        super("Sponsorship");
    }

    @Override
    public EligibilityResult evaluate(Candidate candidate, JobOpportunity job) {
        if (candidate.getWorkRights().contains(job.getCountry())) {
            return result(Status.ELIGIBLE, "Existing work rights make sponsorship unnecessary.");
        }
        if (job.isSponsors()) {
            return result(Status.ELIGIBLE, "The employer offers sponsorship for this job.");
        }
        return result(Status.INELIGIBLE, "The employer does not offer the required sponsorship.");
    }
}
