package com.borderless.controller;

import com.borderless.dto.AssessmentRequest;
import com.borderless.dto.AssessmentResponse;
import com.borderless.service.AssessmentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assessments")
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    /**
     * Assesses one candidate against one job.
     * Nothing is saved, so this returns 200 OK with the decision and its reasons.
     */
    @PostMapping(consumes = "application/json")
    public AssessmentResponse assess(@Valid @RequestBody AssessmentRequest request) {
        return AssessmentResponse.from(assessmentService.assess(request.candidateId(), request.jobId()));
    }
}
