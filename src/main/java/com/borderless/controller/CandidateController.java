package com.borderless.controller;

import com.borderless.dto.AssessmentResponse;
import com.borderless.dto.CandidateResponse;
import com.borderless.dto.CreateCandidateRequest;
import com.borderless.persistence.CandidateProfile;
import com.borderless.service.AssessmentService;
import com.borderless.service.CandidateService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/candidates")
public class CandidateController {

    private final CandidateService candidateService;
    private final AssessmentService assessmentService;

    public CandidateController(CandidateService candidateService, AssessmentService assessmentService) {
        this.candidateService = candidateService;
        this.assessmentService = assessmentService;
    }

    @GetMapping
    public List<CandidateResponse> list() {
        return candidateService.findAll().stream().map(CandidateResponse::from).toList();
    }

    @GetMapping("/{id}")
    public CandidateResponse get(@PathVariable Long id) {
        return CandidateResponse.from(candidateService.findById(id));
    }

    /** Creates a candidate and returns 201 Created with a Location header. */
    @PostMapping(consumes = "application/json")
    public ResponseEntity<CandidateResponse> create(@Valid @RequestBody CreateCandidateRequest request) {
        CandidateProfile saved = candidateService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).body(CandidateResponse.from(saved));
    }

    /** Checks this candidate against every job: where can they work? */
    @GetMapping("/{id}/assessments")
    public List<AssessmentResponse> assessAllJobs(@PathVariable Long id) {
        return assessmentService.assessAllJobs(id).stream().map(AssessmentResponse::from).toList();
    }
}
