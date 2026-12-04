package com.borderless.eligibility;

import java.util.Set;

public final class JobOpportunity {
    private final String country;
    private final boolean sponsors;
    private final Set<String> requiredSkills;

    public JobOpportunity(String country, boolean sponsors, Set<String> requiredSkills) {
        this.country = AssessmentInput.normalize(country, "country");
        this.sponsors = sponsors;
        this.requiredSkills = AssessmentInput.normalize(requiredSkills, "requiredSkills");
    }

    public String getCountry() {
        return country;
    }

    public boolean isSponsors() {
        return sponsors;
    }

    public Set<String> getRequiredSkills() {
        return requiredSkills;
    }
}
