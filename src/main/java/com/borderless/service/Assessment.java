package com.borderless.service;

import com.borderless.eligibility.EligibilityResult;
import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.JobPosting;

/** One assessment: which candidate, which job, and what the engine decided. */
public record Assessment(CandidateProfile candidate, JobPosting job, EligibilityResult result) {
}
