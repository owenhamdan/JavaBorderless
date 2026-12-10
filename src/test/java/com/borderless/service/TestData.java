package com.borderless.service;

import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.JobPosting;
import java.util.Set;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Builds entities for unit tests. The id is normally set by the database,
 * so here it is set directly to act like a saved record.
 */
final class TestData {

    private TestData() {
    }

    static CandidateProfile candidate(Long id, String name, Set<String> workRights,
                                      Set<String> visaPathways, Set<String> skills) {
        CandidateProfile profile = new CandidateProfile(name, "ES", workRights, visaPathways, skills);
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }

    static JobPosting job(Long id, String title, String country, boolean sponsors, Set<String> requiredSkills) {
        JobPosting job = new JobPosting(title, "Test Employer", country, sponsors, requiredSkills);
        ReflectionTestUtils.setField(job, "id", id);
        return job;
    }
}
