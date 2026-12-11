package com.borderless.web;

import com.borderless.dto.AssessmentResponse;
import com.borderless.dto.CandidateResponse;
import com.borderless.dto.CreateCandidateRequest;
import com.borderless.exception.DuplicateResourceException;
import com.borderless.persistence.CandidateProfile;
import com.borderless.service.AssessmentService;
import com.borderless.service.CandidateService;
import com.borderless.web.form.CandidateForm;
import com.borderless.web.form.FormValidator;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/** Pages for candidates: the list, the "add" form and one candidate's results for every job. */
@Controller
@RequestMapping("/candidates")
public class CandidatePageController {

    private static final String LIST_VIEW = "candidates/list";
    private static final String FORM_VIEW = "candidates/form";
    private static final String DETAIL_VIEW = "candidates/detail";

    private final CandidateService candidateService;
    private final AssessmentService assessmentService;
    private final FormValidator formValidator;

    public CandidatePageController(CandidateService candidateService, AssessmentService assessmentService,
                                   FormValidator formValidator) {
        this.candidateService = candidateService;
        this.assessmentService = assessmentService;
        this.formValidator = formValidator;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("candidates",
                candidateService.findAll().stream().map(CandidateResponse::from).toList());
        return LIST_VIEW;
    }

    @GetMapping("/new")
    public String newCandidate(Model model) {
        model.addAttribute("candidateForm", new CandidateForm());
        return FORM_VIEW;
    }

    /**
     * Saves the candidate and redirects to their page, so reloading does not submit the form twice.
     * If the input is invalid (400) or the name is taken (409), the form is shown again
     * with what the user typed and a message under each field that needs fixing.
     */
    @PostMapping
    public String create(@ModelAttribute("candidateForm") CandidateForm form, BindingResult errors,
                         HttpServletResponse response, RedirectAttributes redirect) {
        CreateCandidateRequest request = formValidator.validate(form, errors);
        if (errors.hasErrors()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return FORM_VIEW;
        }
        try {
            CandidateProfile saved = candidateService.create(request);
            redirect.addFlashAttribute("notice", saved.getFullName() + " was added.");
            return "redirect:/candidates/" + saved.getId();
        } catch (DuplicateResourceException ex) {
            errors.rejectValue("fullName", "duplicate", ex.getMessage());
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            return FORM_VIEW;
        }
    }

    /** One candidate checked against every job: where can they work? */
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        CandidateResponse candidate = CandidateResponse.from(candidateService.findById(id));
        List<AssessmentView> assessments = AssessmentView.bestFirst(
                assessmentService.assessAllJobs(id).stream().map(AssessmentResponse::from).toList());
        model.addAttribute("candidate", candidate);
        model.addAttribute("assessments", assessments);
        model.addAttribute("summary", OutcomeSummary.of(assessments));
        return DETAIL_VIEW;
    }
}
