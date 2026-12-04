package com.borderless.eligibility;

import java.util.Set;

public final class Candidate {
    private final String citizenship;
    private final Set<String> workRights;
    private final Set<String> visaPathways;
    private final Set<String> skills;

    public Candidate(String citizenship, Set<String> workRights, Set<String> visaPathways,
                     Set<String> skills) {
        this.citizenship = AssessmentInput.normalize(citizenship, "citizenship");
        this.workRights = AssessmentInput.normalize(workRights, "workRights");
        this.visaPathways = AssessmentInput.normalize(visaPathways, "visaPathways");
        this.skills = AssessmentInput.normalize(skills, "skills");
    }

    public String getCitizenship() {
        return citizenship;
    }

    public Set<String> getWorkRights() {
        return workRights;
    }

    public Set<String> getVisaPathways() {
        return visaPathways;
    }

    public Set<String> getSkills() {
        return skills;
    }
}
