package com.borderless.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.borderless.dto.CandidateResponse;
import com.borderless.dto.CreateCandidateRequest;
import com.borderless.eligibility.Status;
import com.borderless.exception.CandidateNotFoundException;
import com.borderless.exception.DuplicateResourceException;
import com.borderless.persistence.CandidateProfile;
import com.borderless.service.AssessmentService;
import com.borderless.service.CandidateService;
import com.borderless.web.form.CandidateForm;
import com.borderless.web.form.FormValidator;
import com.borderless.web.view.AssessmentView;
import com.borderless.web.view.Outcome;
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

/**
 * Unit tests for CandidatePageController. The services are mocked, so no server,
 * database or template is involved: only the controller's own decisions are tested.
 */
@ExtendWith(MockitoExtension.class)
class CandidatePageControllerTest {

    private static ValidatorFactory validatorFactory;

    @Mock
    private CandidateService candidateService;

    @Mock
    private AssessmentService assessmentService;

    private CandidatePageController controller;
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
        controller = new CandidatePageController(candidateService, assessmentService,
                new FormValidator(validatorFactory.getValidator()));
        response = new MockHttpServletResponse();
        redirect = new RedirectAttributesModelMap();
    }

    @Test
    void list_showsEveryCandidate() {
        // Arrange
        when(candidateService.findAll()).thenReturn(List.of(
                WebTestData.candidate(1L, "Lucia Martin"), WebTestData.candidate(2L, "Diego Ramirez")));
        Model model = new ExtendedModelMap();

        // Act
        String view = controller.list(model);

        // Assert
        assertEquals("candidates/list", view);
        List<?> candidates = assertInstanceOf(List.class, model.getAttribute("candidates"));
        assertEquals(List.of("Lucia Martin", "Diego Ramirez"),
                candidates.stream().map(c -> ((CandidateResponse) c).fullName()).toList());
    }

    @Test
    void newCandidate_showsAnEmptyForm() {
        Model model = new ExtendedModelMap();

        String view = controller.newCandidate(model);

        assertEquals("candidates/form", view);
        assertInstanceOf(CandidateForm.class, model.getAttribute("candidateForm"));
    }

    @Test
    void create_savesTheCandidateAndRedirectsToTheirPage_whenTheFormIsValid() {
        // Arrange
        CandidateForm form = form("Ana Silva", "PT", "PT", "ES, GB", "Java, SQL");
        BindingResult errors = errorsFor(form);
        when(candidateService.create(any())).thenReturn(WebTestData.candidate(7L, "Ana Silva"));
        ArgumentCaptor<CreateCandidateRequest> sent = ArgumentCaptor.forClass(CreateCandidateRequest.class);

        // Act
        String view = controller.create(form, errors, response, redirect);

        // Assert
        assertEquals("redirect:/candidates/7", view);
        assertEquals("Ana Silva was added.", redirect.getFlashAttributes().get("notice"));
        verify(candidateService).create(sent.capture());
        assertEquals(new CreateCandidateRequest(
                "Ana Silva", "PT", Set.of("PT"), Set.of("ES", "GB"), Set.of("Java", "SQL")), sent.getValue());
    }

    @Test
    void create_showsTheFormAgainWith400AndSavesNothing_whenTheFormIsInvalid() {
        // Arrange
        CandidateForm form = form(" ", "Spain", "", "", "");
        BindingResult errors = errorsFor(form);

        // Act
        String view = controller.create(form, errors, response, redirect);

        // Assert
        assertEquals("candidates/form", view);
        assertEquals(400, response.getStatus());
        assertTrue(errors.hasFieldErrors("fullName"));
        assertTrue(errors.hasFieldErrors("citizenship"));
        verify(candidateService, never()).create(any());
    }

    @Test
    void create_showsTheFormAgainWith409_whenTheNameIsAlreadyTaken() {
        // Arrange
        CandidateForm form = form("Lucia Martin", "ES", "", "", "");
        BindingResult errors = errorsFor(form);
        when(candidateService.create(any()))
                .thenThrow(new DuplicateResourceException("Candidate", "full name", "Lucia Martin"));

        // Act
        String view = controller.create(form, errors, response, redirect);

        // Assert
        assertEquals("candidates/form", view);
        assertEquals(409, response.getStatus());
        assertEquals("Candidate with full name 'Lucia Martin' already exists",
                errors.getFieldError("fullName").getDefaultMessage());
        assertTrue(redirect.getFlashAttributes().isEmpty());
    }

    @Test
    void detail_listsTheCandidatesJobsWithTheBestOutcomeFirst() {
        // Arrange
        CandidateProfile lucia = WebTestData.candidate(1L, "Lucia Martin");
        when(candidateService.findById(1L)).thenReturn(lucia);
        when(assessmentService.assessAllJobs(1L)).thenReturn(List.of(
                WebTestData.assessment(lucia, WebTestData.job(10L, "Data Analyst"), Status.INELIGIBLE),
                WebTestData.assessment(lucia, WebTestData.job(11L, "Backend Engineer"), Status.CONDITIONAL),
                WebTestData.assessment(lucia, WebTestData.job(12L, "Junior Java Developer"), Status.ELIGIBLE)));
        Model model = new ExtendedModelMap();

        // Act
        String view = controller.detail(1L, model);

        // Assert
        assertEquals("candidates/detail", view);
        assertEquals("Lucia Martin", ((CandidateResponse) model.getAttribute("candidate")).fullName());
        List<?> assessments = assertInstanceOf(List.class, model.getAttribute("assessments"));
        assertEquals(List.of(Outcome.ELIGIBLE, Outcome.CONDITIONAL, Outcome.INELIGIBLE),
                assessments.stream().map(a -> ((AssessmentView) a).outcome()).toList());
        assertEquals(new OutcomeSummary(1, 1, 1), model.getAttribute("summary"));
    }

    @Test
    void detail_letsNotFoundThrough_soTheErrorHandlerCanShowThe404Page() {
        // Arrange
        when(candidateService.findById(99L)).thenThrow(new CandidateNotFoundException(99L));

        // Act + Assert
        assertThrows(CandidateNotFoundException.class, () -> controller.detail(99L, new ExtendedModelMap()));
        verify(assessmentService, never()).assessAllJobs(any());
    }

    @Test
    void create_doesNotTouchTheResponseStatus_whenItRedirects() {
        // Arrange
        CandidateForm form = form("Ana Silva", "PT", "", "", "");
        when(candidateService.create(any())).thenReturn(WebTestData.candidate(7L, "Ana Silva"));

        // Act
        controller.create(form, errorsFor(form), response, redirect);

        // Assert
        assertEquals(200, response.getStatus());
        assertFalse(redirect.getFlashAttributes().isEmpty());
    }

    private static CandidateForm form(String fullName, String citizenship, String workRights,
                                      String visaPathways, String skills) {
        CandidateForm form = new CandidateForm();
        form.setFullName(fullName);
        form.setCitizenship(citizenship);
        form.setWorkRights(workRights);
        form.setVisaPathways(visaPathways);
        form.setSkills(skills);
        return form;
    }

    private static BindingResult errorsFor(CandidateForm form) {
        return new BeanPropertyBindingResult(form, "candidateForm");
    }
}
