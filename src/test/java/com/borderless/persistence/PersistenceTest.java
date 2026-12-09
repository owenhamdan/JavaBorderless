package com.borderless.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.borderless.eligibility.EligibilityEngine;
import com.borderless.eligibility.EligibilityResult;
import com.borderless.eligibility.Status;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PersistenceTest {

    @Autowired
    private CandidateProfileRepository candidates;

    @Autowired
    private JobPostingRepository jobs;

    @Autowired
    private EntityManager entityManager;

    private final EligibilityEngine engine = new EligibilityEngine();

    @Test
    void seedDataIsLoaded() {
        assertEquals(3, candidates.count());
        assertEquals(3, jobs.count());

        CandidateProfile lucia = candidates.findByFullName("Lucia Martin").orElseThrow();
        assertEquals("ES", lucia.getCitizenship());
        assertEquals(Set.of("ES"), lucia.getWorkRights());
        assertEquals(Set.of("GB"), lucia.getVisaPathways());
        assertEquals(Set.of("Java", "Git", "SQL"), lucia.getSkills());

        JobPosting backend = jobs.findByTitle("Backend Engineer").orElseThrow();
        assertTrue(backend.isSponsors());
        assertEquals(Set.of("Java", "Spring"), backend.getRequiredSkills());
    }

    @Test
    void candidateWithCollectionsIsSavedAndReloaded() {
        CandidateProfile saved = candidates.save(new CandidateProfile(
                "Zaid Test", "JO", Set.of("JO"), Set.of("ES", "GB"), Set.of("Java", "JPA")));
        reloadFromDatabase();

        CandidateProfile reloaded = candidates.findById(saved.getId()).orElseThrow();
        assertEquals("Zaid Test", reloaded.getFullName());
        assertEquals(Set.of("JO"), reloaded.getWorkRights());
        assertEquals(Set.of("ES", "GB"), reloaded.getVisaPathways());
        assertEquals(Set.of("Java", "JPA"), reloaded.getSkills());
    }

    @Test
    void updatingACollectionReplacesItsContents() {
        CandidateProfile diego = candidates.findByFullName("Diego Ramirez").orElseThrow();
        diego.setWorkRights(Set.of("ES"));
        diego.setVisaPathways(null);
        reloadFromDatabase();

        CandidateProfile reloaded = candidates.findById(diego.getId()).orElseThrow();
        assertEquals(Set.of("ES"), reloaded.getWorkRights());
        assertTrue(reloaded.getVisaPathways().isEmpty());
    }

    @Test
    void jobsCanBeFoundByCountryIgnoringCase() {
        List<JobPosting> inSpain = jobs.findByCountryIgnoreCase("es");

        assertEquals(1, inSpain.size());
        assertEquals("Junior Java Developer", inSpain.get(0).getTitle());
    }

    @Test
    void seedFixturesProduceAllThreeOutcomesInTheEngine() {
        JobPosting javaJob = jobs.findByTitle("Junior Java Developer").orElseThrow();
        JobPosting dataJob = jobs.findByTitle("Data Analyst").orElseThrow();

        assertEquals(Status.ELIGIBLE, assess("Lucia Martin", javaJob).getStatus());
        assertEquals(Status.CONDITIONAL, assess("Diego Ramirez", javaJob).getStatus());
        assertEquals(Status.INELIGIBLE, assess("Emma Clarke", javaJob).getStatus());
        assertEquals(Status.INELIGIBLE, assess("Lucia Martin", dataJob).getStatus());
        assertEquals(Status.ELIGIBLE, assess("Emma Clarke", dataJob).getStatus());
    }

    private EligibilityResult assess(String candidateName, JobPosting job) {
        CandidateProfile candidate = candidates.findByFullName(candidateName).orElseThrow();
        return engine.assess(candidate.toCandidate(), job.toJobOpportunity());
    }

    private void reloadFromDatabase() {
        entityManager.flush();
        entityManager.clear();
    }
}