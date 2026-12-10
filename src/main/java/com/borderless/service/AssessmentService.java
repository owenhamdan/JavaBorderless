package com.borderless.service;

import com.borderless.eligibility.EligibilityEngine;
import com.borderless.eligibility.EligibilityResult;
import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.JobPosting;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Assessment orchestration (slide 5): load the data from persistence,
 * turn it into engine inputs, run the engine, and return the result.
 */
@Service
public class AssessmentService {

    private final CandidateService candidateService;
    private final JobService jobService;
    private final EligibilityEngine engine;

    public AssessmentService(CandidateService candidateService, JobService jobService,
                             EligibilityEngine engine) {
        this.candidateService = candidateService;
        this.jobService = jobService;
        this.engine = engine;
    }

    /** Assesses one candidate against one job. */
    @Transactional(readOnly = true)
    public Assessment assess(Long candidateId, Long jobId) {
        CandidateProfile candidate = candidateService.findById(candidateId);
        JobPosting job = jobService.findById(jobId);
        return run(candidate, job);
    }

    /** Assesses one candidate against every job: "know where you can work". */
    @Transactional(readOnly = true)
    public List<Assessment> assessAllJobs(Long candidateId) {
        CandidateProfile candidate = candidateService.findById(candidateId);
        return jobService.findAll(null).stream()
                .map(job -> run(candidate, job))
                .toList();
    }

    private Assessment run(CandidateProfile candidate, JobPosting job) {
        EligibilityResult result = engine.assess(candidate.toCandidate(), job.toJobOpportunity());
        return new Assessment(candidate, job, result);
    }
}
