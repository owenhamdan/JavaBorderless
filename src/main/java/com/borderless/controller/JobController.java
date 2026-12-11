package com.borderless.controller;

import com.borderless.dto.CreateJobRequest;
import com.borderless.dto.JobResponse;
import com.borderless.persistence.JobPosting;
import com.borderless.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    /** Lists all jobs. Add ?country=ES to see only the jobs in one country. */
    @GetMapping
    public List<JobResponse> list(@RequestParam(required = false) String country) {
        return jobService.findAll(country).stream().map(JobResponse::from).toList();
    }

    @GetMapping("/{id}")
    public JobResponse get(@PathVariable Long id) {
        return JobResponse.from(jobService.findById(id));
    }

    @PostMapping(consumes = "application/json")
    public ResponseEntity<JobResponse> create(@Valid @RequestBody CreateJobRequest request) {
        JobPosting saved = jobService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(JobResponse.from(saved));
    }
}
