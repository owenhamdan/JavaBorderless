package com.borderless.web;

import com.borderless.dto.AssessmentResponse;
import com.borderless.dto.CreateJobRequest;
import com.borderless.dto.JobResponse;
import com.borderless.exception.DuplicateResourceException;
import com.borderless.persistence.JobPosting;
import com.borderless.service.AssessmentService;
import com.borderless.service.CandidateService;
import com.borderless.service.JobService;
import com.borderless.web.form.FormValidator;
import com.borderless.web.form.JobForm;
import com.borderless.web.view.AssessmentView;
import com.borderless.web.view.OutcomeSummary;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Pages for jobs: the list (optionally for one country), the "add" form and one job's results for every candidate. */
@Controller
@RequestMapping("/jobs")
public class JobPageController {

    private static final String LIST_VIEW = "jobs/list";
    private static final String FORM_VIEW = "jobs/form";
    private static final String DETAIL_VIEW = "jobs/detail";

    private final JobService jobService;
    private final CandidateService candidateService;
    private final AssessmentService assessmentService;
    private final FormValidator formValidator;

    public JobPageController(JobService jobService, CandidateService candidateService,
                             AssessmentService assessmentService, FormValidator formValidator) {
        this.jobService = jobService;
        this.candidateService = candidateService;
        this.assessmentService = assessmentService;
        this.formValidator = formValidator;
    }

    /** Lists every job, or only the jobs in one country when ?country=ES is given. */
    @GetMapping
    public String list(@RequestParam(required = false) String country, Model model) {
        List<JobResponse> jobs = jobService.findAll(country).stream()
                .map(JobResponse::from)
                .sorted(Comparator.comparing(JobResponse::id))
                .toList();
        List<String> countriesWithJobs = jobService.findAll(null).stream()
                .map(JobPosting::getCountry)
                .distinct()
                .sorted()
                .toList();
        model.addAttribute("jobs", jobs);
        model.addAttribute("countriesWithJobs", countriesWithJobs);
        model.addAttribute("country", country == null ? "" : country.strip().toUpperCase(Locale.ROOT));
        return LIST_VIEW;
    }

    @GetMapping("/new")
    public String newJob(Model model) {
        model.addAttribute("jobForm", new JobForm());
        return FORM_VIEW;
    }

    /**
     * Saves the job and redirects to its page. Invalid input (400) or a title that is
     * already taken (409) shows the form again with the problems marked.
     */
    @PostMapping
    public String create(@ModelAttribute("jobForm") JobForm form, BindingResult errors,
                         HttpServletResponse response, RedirectAttributes redirect) {
        CreateJobRequest request = formValidator.validate(form, errors);
        if (errors.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return FORM_VIEW;
        }
        try {
            JobPosting saved = jobService.create(request);
            redirect.addFlashAttribute("notice", saved.getTitle() + " was added.");
            return "redirect:/jobs/" + saved.getId();
        } catch (DuplicateResourceException ex) {
            errors.rejectValue("title", "duplicate", ex.getMessage());
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            return FORM_VIEW;
        }
    }

    /** One job checked against every candidate: who can take it? */
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        JobResponse job = JobResponse.from(jobService.findById(id));
        List<AssessmentView> assessments = AssessmentView.bestFirst(
                candidateService.findAll().stream()
                        .map(candidate -> assessmentService.assess(candidate.getId(), id))
                        .map(AssessmentResponse::from)
                        .toList());
        model.addAttribute("job", job);
        model.addAttribute("assessments", assessments);
        model.addAttribute("summary", OutcomeSummary.of(assessments));
        return DETAIL_VIEW;
    }
}
