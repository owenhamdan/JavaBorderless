package com.borderless.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.borderless.dto.CandidateResponse;
import com.borderless.dto.JobResponse;
import com.borderless.eligibility.Status;
import com.borderless.exception.JobNotFoundException;
import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.JobPosting;
import com.borderless.service.AssessmentService;
import com.borderless.service.CandidateService;
import com.borderless.service.JobService;
import com.borderless.web.view.AssessmentView;
import com.borderless.web.view.Outcome;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

/** Unit tests for AssessmentPageController with mocked services. */
@ExtendWith(MockitoExtension.class)
class AssessmentPageControllerTest {

    @Mock
    private CandidateService candidateService;

    @Mock
    private JobService jobService;

    @Mock
    private AssessmentService assessmentService;

    private AssessmentPageController controller;
    private MockHttpServletResponse response;
    private Model model;

    @BeforeEach
    void setUp() {
        controller = new AssessmentPageController(candidateService, jobService, assessmentService);
        response = new MockHttpServletResponse();
        model = new ExtendedModelMap();
    }

    @Test
    void dropDowns_offerEveryCandidateAndEveryJob() {
        // Arrange
        when(candidateService.findAll()).thenReturn(List.of(WebTestData.candidate(1L, "Lucia Martin")));
        when(jobService.findAll(null)).thenReturn(List.of(WebTestData.job(1L, "Junior Java Developer")));

        // Act
        List<CandidateResponse> candidates = controller.candidates();
        List<JobResponse> jobs = controller.jobs();

        // Assert
        assertEquals(List.of("Lucia Martin"), candidates.stream().map(CandidateResponse::fullName).toList());
        assertEquals(List.of("Junior Java Developer"), jobs.stream().map(JobResponse::title).toList());
    }

    @Test
    void assessment_showsOnlyTheForm_whenNothingIsChosenYet() {
        // Act
        String view = controller.assessment(null, null, model, response);

        // Assert
        assertEquals("assessment", view);
        assertEquals(200, response.getStatus());
        assertFalse(model.containsAttribute("result"));
        verify(assessmentService, never()).assess(any(), any());
    }

    @Test
    void assessment_asksForTheJobWith400_whenOnlyACandidateIsChosen() {
        // Act
        String view = controller.assessment(2L, null, model, response);

        // Assert
        assertEquals("assessment", view);
        assertEquals(400, response.getStatus());
        assertEquals(false, model.getAttribute("candidateMissing"));
        assertEquals(true, model.getAttribute("jobMissing"));
        assertEquals(2L, model.getAttribute("candidateId"));
        verify(assessmentService, never()).assess(any(), any());
    }

    @Test
    void assessment_asksForTheCandidateWith400_whenOnlyAJobIsChosen() {
        // Act
        controller.assessment(null, 1L, model, response);

        // Assert
        assertEquals(400, response.getStatus());
        assertEquals(true, model.getAttribute("candidateMissing"));
        assertEquals(false, model.getAttribute("jobMissing"));
        assertNull(model.getAttribute("result"));
    }

    @Test
    void assessment_showsTheDecision_whenBothAreChosen() {
        // Arrange
        CandidateProfile diego = WebTestData.candidate(2L, "Diego Ramirez");
        JobPosting javaJob = WebTestData.job(1L, "Junior Java Developer");
        when(assessmentService.assess(2L, 1L))
                .thenReturn(WebTestData.assessment(diego, javaJob, Status.CONDITIONAL));

        // Act
        String view = controller.assessment(2L, 1L, model, response);

        // Assert
        assertEquals("assessment", view);
        assertEquals(200, response.getStatus());
        AssessmentView result = (AssessmentView) model.getAttribute("result");
        assertEquals(Outcome.CONDITIONAL, result.outcome());
        assertEquals("Diego Ramirez", result.candidateName());
        assertEquals("Diego Ramirez", ((CandidateResponse) model.getAttribute("candidate")).fullName());
        assertEquals("Junior Java Developer", ((JobResponse) model.getAttribute("job")).title());
    }

    @Test
    void assessment_letsNotFoundThrough_soTheErrorHandlerCanShowThe404Page() {
        // Arrange
        when(assessmentService.assess(2L, 99L)).thenThrow(new JobNotFoundException(99L));

        // Act + Assert
        assertThrows(JobNotFoundException.class, () -> controller.assessment(2L, 99L, model, response));
    }

    @Test
    void home_showsTheStartPage() {
        assertEquals("index", controller.home());
    }
}
