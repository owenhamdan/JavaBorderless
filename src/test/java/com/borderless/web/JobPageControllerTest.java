package com.borderless.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.borderless.dto.CreateJobRequest;
import com.borderless.dto.JobResponse;
import com.borderless.eligibility.Status;
import com.borderless.exception.DuplicateResourceException;
import com.borderless.exception.JobNotFoundException;
import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.JobPosting;
import com.borderless.service.AssessmentService;
import com.borderless.service.CandidateService;
import com.borderless.service.JobService;
import com.borderless.web.form.FormValidator;
import com.borderless.web.form.JobForm;
import com.borderless.web.view.AssessmentView;
import com.borderless.web.view.OutcomeSummary;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

/** Unit tests for JobPageController with mocked services. */
@ExtendWith(MockitoExtension.class)
class JobPageControllerTest {

    private static ValidatorFactory validatorFactory;

    @Mock
    private JobService jobService;

    @Mock
    private CandidateService candidateService;

    @Mock
    private AssessmentService assessmentService;

    private JobPageController controller;
    private MockHttpServletResponse response;
    private RedirectAttributesModelMap redirect;

    @BeforeAll
    static void createValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @BeforeEach
    void setUp() {
        controller = new JobPageController(jobService, candidateService, assessmentService,
                new FormValidator(validatorFactory.getValidator()));
        response = new MockHttpServletResponse();
        redirect = new RedirectAttributesModelMap();
    }

    @Test
    void list_showsTheJobsOfOneCountrySortedById_andOffersEveryCountryThatHasJobs() {
        // Arrange
        JobPosting madrid = job(2L, "Java Developer", "ES");
        JobPosting sevilla = job(1L, "Data Analyst", "ES");
        JobPosting london = job(3L, "Backend Engineer", "GB");
        when(jobService.findAll(" es ")).thenReturn(List.of(madrid, sevilla));
        when(jobService.findAll(null)).thenReturn(List.of(sevilla, madrid, london));
        Model model = new ExtendedModelMap();

        // Act
        String view = controller.list(" es ", model);

        // Assert
        assertEquals("jobs/list", view);
        List<?> jobs = assertInstanceOf(List.class, model.getAttribute("jobs"));
        assertEquals(List.of(1L, 2L), jobs.stream().map(job -> ((JobResponse) job).id()).toList());
        assertEquals(List.of("ES", "GB"), model.getAttribute("countriesWithJobs"));
        assertEquals("ES", model.getAttribute("country"));
    }

    @Test
    void list_remembersNoCountry_whenNoFilterIsGiven() {
        // Arrange
        when(jobService.findAll(null)).thenReturn(List.of());
        Model model = new ExtendedModelMap();

        // Act
        controller.list(null, model);

        // Assert
        assertEquals("", model.getAttribute("country"));
    }

    @Test
    void newJob_showsAnEmptyForm() {
        Model model = new ExtendedModelMap();

        String view = controller.newJob(model);

        assertEquals("jobs/form", view);
        JobForm form = assertInstanceOf(JobForm.class, model.getAttribute("jobForm"));
        assertEquals("", form.getTitle());
    }

    @Test
    void create_savesTheJobAndRedirectsToItsPage_whenTheFormIsValid() {
        // Arrange
        JobForm form = form("Java Intern", "Lisbon Labs", "pt", true, "Java, Git");
        BindingResult errors = errorsFor(form);
        when(jobService.create(any())).thenReturn(job(9L, "Java Intern", "PT"));
        ArgumentCaptor<CreateJobRequest> sent = ArgumentCaptor.forClass(CreateJobRequest.class);

        // Act
        String view = controller.create(form, errors, response, redirect);

        // Assert
        assertEquals("redirect:/jobs/9", view);
        assertEquals("Java Intern was added.", redirect.getFlashAttributes().get("notice"));
        verify(jobService).create(sent.capture());
        assertEquals(new CreateJobRequest("Java Intern", "Lisbon Labs", "pt", true, Set.of("Java", "Git")),
                sent.getValue());
    }

    @Test
    void create_showsTheFormAgainWith400AndSavesNothing_whenTheFormIsInvalid() {
        // Arrange
        JobForm form = form("", "", "Portugal", false, "");
        BindingResult errors = errorsFor(form);

        // Act
        String view = controller.create(form, errors, response, redirect);

        // Assert
        assertEquals("jobs/form", view);
        assertEquals(400, response.getStatus());
        assertTrue(errors.hasFieldErrors("title"));
        assertTrue(errors.hasFieldErrors("employer"));
        assertTrue(errors.hasFieldErrors("country"));
        verify(jobService, never()).create(any());
    }

    @Test
    void create_showsTheFormAgainWith409_whenTheTitleIsAlreadyTaken() {
        // Arrange
        JobForm form = form("Data Analyst", "Other Ltd", "ES", false, "");
        BindingResult errors = errorsFor(form);
        when(jobService.create(any())).thenThrow(new DuplicateResourceException("Job", "title", "Data Analyst"));

        // Act
        String view = controller.create(form, errors, response, redirect);

        // Assert
        assertEquals("jobs/form", view);
        assertEquals(409, response.getStatus());
        assertEquals("Job with title 'Data Analyst' already exists", errors.getFieldError("title").getDefaultMessage());
    }

    @Test
    void detail_checksEveryCandidateAgainstTheJob_bestOutcomeFirst() {
        // Arrange
        JobPosting javaJob = job(1L, "Junior Java Developer", "ES");
        CandidateProfile emma = WebTestData.candidate(3L, "Emma Clarke");
        CandidateProfile lucia = WebTestData.candidate(1L, "Lucia Martin");
        when(jobService.findById(1L)).thenReturn(javaJob);
        when(candidateService.findAll()).thenReturn(List.of(emma, lucia));
        when(assessmentService.assess(3L, 1L)).thenReturn(WebTestData.assessment(emma, javaJob, Status.INELIGIBLE));
        when(assessmentService.assess(1L, 1L)).thenReturn(WebTestData.assessment(lucia, javaJob, Status.ELIGIBLE));
        Model model = new ExtendedModelMap();

        // Act
        String view = controller.detail(1L, model);

        // Assert
        assertEquals("jobs/detail", view);
        List<?> assessments = assertInstanceOf(List.class, model.getAttribute("assessments"));
        assertEquals(List.of("Lucia Martin", "Emma Clarke"),
                assessments.stream().map(a -> ((AssessmentView) a).candidateName()).toList());
        assertEquals(new OutcomeSummary(1, 0, 1), model.getAttribute("summary"));
    }

    @Test
    void detail_letsNotFoundThrough_withoutAssessingAnyone() {
        // Arrange
        when(jobService.findById(99L)).thenThrow(new JobNotFoundException(99L));

        // Act + Assert
        assertThrows(JobNotFoundException.class, () -> controller.detail(99L, new ExtendedModelMap()));
        verify(candidateService, never()).findAll();
    }

    private static JobPosting job(Long id, String title, String country) {
        JobPosting job = WebTestData.job(id, title);
        job.setCountry(country);
        return job;
    }

    private static JobForm form(String title, String employer, String country, boolean sponsors, String skills) {
        JobForm form = new JobForm();
        form.setTitle(title);
        form.setEmployer(employer);
        form.setCountry(country);
        form.setSponsors(sponsors);
        form.setRequiredSkills(skills);
        return form;
    }

    private static BindingResult errorsFor(JobForm form) {
        return new BeanPropertyBindingResult(form, "jobForm");
    }
}
