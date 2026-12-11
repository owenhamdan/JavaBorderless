package com.borderless.service;

import com.borderless.dto.CreateJobRequest;
import com.borderless.exception.DuplicateResourceException;
import com.borderless.exception.JobNotFoundException;
import com.borderless.persistence.JobPosting;
import com.borderless.persistence.JobPostingRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class JobService {

    private final JobPostingRepository jobs;

    public JobService(JobPostingRepository jobs) {
        this.jobs = jobs;
    }

    /** Returns all jobs, or only the jobs in one country when country is given. */
    @Transactional(readOnly = true)
    public List<JobPosting> findAll(String country) {
        if (country == null || country.isBlank()) {
            return jobs.findAll(Sort.by("id"));
        }
        return jobs.findByCountryIgnoreCase(country.strip());
    }

    @Transactional(readOnly = true)
    public JobPosting findById(Long id) {
        return jobs.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
    }

    /**
     * Saves a new job. The title must be unique,
     * because the repository looks jobs up by title.
     */
    @Transactional
    public JobPosting create(CreateJobRequest request) {
        String title = request.title().strip();
        if (jobs.findByTitle(title).isPresent()) {
            throw new DuplicateResourceException("Job", "title", title);
        }
        JobPosting job = new JobPosting(
                title,
                request.employer().strip(),
                InputCleaner.countryCode(request.country()),
                request.sponsors(),
                InputCleaner.skills(request.requiredSkills()));
        try {
            return jobs.saveAndFlush(job);
        } catch (DataIntegrityViolationException ex) {
            if (DuplicateResourceException.isUniqueViolation(ex)) {
                throw new DuplicateResourceException("Job", "title", title);
            }
            throw ex;
        }
    }
}
