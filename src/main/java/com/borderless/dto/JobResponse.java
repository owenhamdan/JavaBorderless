package com.borderless.dto;

import com.borderless.persistence.JobPosting;

import java.util.List;

/** JSON view of a job posting. */
public record JobResponse(
        Long id,
        String title,
        String employer,
        String country,
        boolean sponsors,
        List<String> requiredSkills) {

    public static JobResponse from(JobPosting job) {
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getEmployer(),
                job.getCountry(),
                job.isSponsors(),
                job.getRequiredSkills().stream().sorted().toList());
    }
}
