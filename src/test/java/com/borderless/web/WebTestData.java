package com.borderless.web;

import com.borderless.eligibility.EligibilityResult;
import com.borderless.eligibility.Status;
import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.JobPosting;
import com.borderless.service.Assessment;
import java.util.List;
import java.util.Set;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Builds saved-looking entities and assessments for the page controller unit tests.
 * The id is normally set by the database, so here it is set directly.
 */
final class WebTestData {

    private WebTestData() {
    }

    static CandidateProfile candidate(Long id, String name) {
        CandidateProfile profile = new CandidateProfile(name, "ES", Set.of("ES"), Set.of("GB"), Set.of("Java"));
        ReflectionTestUtils.setField(profile, "id", id);
        return profile;
    }

    static JobPosting job(Long id, String title) {
        JobPosting job = new JobPosting(title, "Test Employer", "ES", true, Set.of("Java"));
        ReflectionTestUtils.setField(job, "id", id);
        return job;
    }

    static Assessment assessment(CandidateProfile candidate, JobPosting job, Status status) {
        return new Assessment(candidate, job, new EligibilityResult(status, List.of("Test rule: a reason.")));
    }
}
