package com.borderless.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {

    Optional<JobPosting> findByTitle(String title);

    List<JobPosting> findByCountryIgnoreCase(String country);
}
