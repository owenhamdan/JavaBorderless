package com.borderless.web;

import com.borderless.dto.AssessmentResponse;
import com.borderless.dto.CandidateResponse;
import com.borderless.dto.JobResponse;
import com.borderless.service.Assessment;
import com.borderless.service.AssessmentService;
import com.borderless.service.CandidateService;
import com.borderless.service.JobService;
import com.borderless.web.view.AssessmentView;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * The home page and the eligibility check: pick a candidate and a job, read the decision.
 *
 * <p>Like the REST controllers, this class holds no business rules. It asks the services
 * for data and hands view objects to the Thymeleaf templates.
 */
@Controller
public class AssessmentPageController {

    private final CandidateService candidateService;
    private final JobService jobService;
    private final AssessmentService assessmentService;

    public AssessmentPageController(CandidateService candidateService, JobService jobService,
                                    AssessmentService assessmentService) {
        this.candidateService = candidateService;
        this.jobService = jobService;
        this.assessmentService = assessmentService;
    }

    /** The choices for the "candidate" drop-down. Added to the model of every page in this controller. */
    @ModelAttribute("candidates")
    public List<CandidateResponse> candidates() {
        return candidateService.findAll().stream().map(CandidateResponse::from).toList();
    }

    /** The choices for the "job" drop-down. */
    @ModelAttribute("jobs")
    public List<JobResponse> jobs() {
        return jobService.findAll(null).stream().map(JobResponse::from).toList();
    }

    @GetMapping("/")
    public String home() {
        return "index";
    }

    /**
     * Shows the check form and, once a candidate and a job are chosen, the decision.
     * The choice travels in the address (?candidateId=2&amp;jobId=1), so a result can be
     * reloaded, bookmarked or sent to someone. Nothing is saved.
     */
    @GetMapping("/assessment")
    public String assessment(@RequestParam(required = false) Long candidateId,
                             @RequestParam(required = false) Long jobId,
                             Model model, HttpServletResponse response) {
        model.addAttribute("candidateId", candidateId);
        model.addAttribute("jobId", jobId);
        if (candidateId == null && jobId == null) {
            return "assessment";
        }
        if (candidateId == null || jobId == null) {
            model.addAttribute("candidateMissing", candidateId == null);
            model.addAttribute("jobMissing", jobId == null);
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return "assessment";
        }
        Assessment assessment = assessmentService.assess(candidateId, jobId);
        model.addAttribute("result", AssessmentView.from(AssessmentResponse.from(assessment)));
        model.addAttribute("candidate", CandidateResponse.from(assessment.candidate()));
        model.addAttribute("job", JobResponse.from(assessment.job()));
        return "assessment";
    }
}
