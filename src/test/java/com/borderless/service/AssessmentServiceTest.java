package com.borderless.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.borderless.eligibility.EligibilityEngine;
import com.borderless.eligibility.Status;
import com.borderless.exception.CandidateNotFoundException;
import com.borderless.exception.JobNotFoundException;
import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.JobPosting;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for AssessmentService. The candidate and job services are mocked,
 * so no database or server is started. The real engine is used, because it is plain Java.
 */
@ExtendWith(MockitoExtension.class)
class AssessmentServiceTest {

    @Mock
    private CandidateService candidateService;

    @Mock
    private JobService jobService;

    private AssessmentService assessmentService;

    @BeforeEach
    void setUp() {
        assessmentService = new AssessmentService(candidateService, jobService, new EligibilityEngine());
    }

    @Test
    void assess_returnsEligible_whenCandidateHasWorkRightsAndSkills() {
        // Arrange
        CandidateProfile lucia = TestData.candidate(1L, "Lucia Martin", Set.of("ES"), Set.of(), Set.of("Java"));
        JobPosting javaJob = TestData.job(10L, "Junior Java Developer", "ES", false, Set.of("Java"));
        when(candidateService.findById(1L)).thenReturn(lucia);
        when(jobService.findById(10L)).thenReturn(javaJob);

        // Act
        Assessment assessment = assessmentService.assess(1L, 10L);

        // Assert
        assertEquals(Status.ELIGIBLE, assessment.result().getStatus());
        assertEquals(lucia, assessment.candidate());
        assertEquals(javaJob, assessment.job());
    }

    @Test
    void assess_returnsConditionalWithAllReasons_whenVisaPathwayAndEmployerSponsors() {
        // Arrange
        CandidateProfile diego = TestData.candidate(2L, "Diego Ramirez", Set.of(), Set.of("ES"), Set.of("Java"));
        JobPosting javaJob = TestData.job(10L, "Junior Java Developer", "ES", true, Set.of("Java"));
        when(candidateService.findById(2L)).thenReturn(diego);
        when(jobService.findById(10L)).thenReturn(javaJob);

        // Act
        Assessment assessment = assessmentService.assess(2L, 10L);

        // Assert
        assertEquals(Status.CONDITIONAL, assessment.result().getStatus());
        assertEquals(List.of(
                "Work authorization: A visa pathway is recorded for ES. Visa approval is required.",
                "Sponsorship: The employer offers sponsorship for this job.",
                "Qualifications: The candidate meets the job's skill requirements."
        ), assessment.result().getReasons());
    }

    @Test
    void assess_returnsIneligibleAndNamesMissingSkill_whenSkillIsMissing() {
        // Arrange
        CandidateProfile emma = TestData.candidate(3L, "Emma Clarke", Set.of("ES"), Set.of(), Set.of("SQL"));
        JobPosting javaJob = TestData.job(10L, "Junior Java Developer", "ES", true, Set.of("Java"));
        when(candidateService.findById(3L)).thenReturn(emma);
        when(jobService.findById(10L)).thenReturn(javaJob);

        // Act
        Assessment assessment = assessmentService.assess(3L, 10L);

        // Assert
        assertEquals(Status.INELIGIBLE, assessment.result().getStatus());
        assertTrue(assessment.result().getReasons().get(2).contains("Missing required skills: java"));
    }

    @Test
    void assess_throwsCandidateNotFound_whenCandidateIdIsUnknown() {
        // Arrange
        when(candidateService.findById(99L)).thenThrow(new CandidateNotFoundException(99L));

        // Act + Assert
        CandidateNotFoundException ex = assertThrows(CandidateNotFoundException.class,
                () -> assessmentService.assess(99L, 10L));
        assertEquals("Candidate with id 99 was not found", ex.getMessage());
        verify(jobService, never()).findById(any());
    }

    @Test
    void assess_throwsJobNotFound_whenJobIdIsUnknown() {
        // Arrange
        CandidateProfile lucia = TestData.candidate(1L, "Lucia Martin", Set.of("ES"), Set.of(), Set.of("Java"));
        when(candidateService.findById(1L)).thenReturn(lucia);
        when(jobService.findById(99L)).thenThrow(new JobNotFoundException(99L));

        // Act + Assert
        assertThrows(JobNotFoundException.class, () -> assessmentService.assess(1L, 99L));
    }

    @Test
    void assessAllJobs_assessesCandidateAgainstEveryJobInOrder() {
        // Arrange
        CandidateProfile lucia = TestData.candidate(1L, "Lucia Martin", Set.of("ES"), Set.of("GB"), Set.of("Java", "SQL"));
        JobPosting spain = TestData.job(10L, "Junior Java Developer", "ES", true, Set.of("Java"));
        JobPosting uk = TestData.job(11L, "Data Analyst", "GB", false, Set.of("SQL"));
        JobPosting canada = TestData.job(12L, "Backend Engineer", "CA", true, Set.of("Java"));
        when(candidateService.findById(1L)).thenReturn(lucia);
        when(jobService.findAll(null)).thenReturn(List.of(spain, uk, canada));

        // Act
        List<Assessment> results = assessmentService.assessAllJobs(1L);

        // Assert
        assertEquals(List.of(10L, 11L, 12L), results.stream().map(a -> a.job().getId()).toList());
        assertEquals(List.of(Status.ELIGIBLE, Status.INELIGIBLE, Status.INELIGIBLE),
                results.stream().map(a -> a.result().getStatus()).toList());
    }

    @Test
    void assessAllJobs_returnsEmptyList_whenThereAreNoJobs() {
        // Arrange
        CandidateProfile lucia = TestData.candidate(1L, "Lucia Martin", Set.of("ES"), Set.of(), Set.of());
        when(candidateService.findById(1L)).thenReturn(lucia);
        when(jobService.findAll(null)).thenReturn(List.of());

        // Act
        List<Assessment> results = assessmentService.assessAllJobs(1L);

        // Assert
        assertTrue(results.isEmpty());
    }

    @Test
    void assessAllJobs_throwsCandidateNotFound_whenCandidateIdIsUnknown() {
        // Arrange
        when(candidateService.findById(99L)).thenThrow(new CandidateNotFoundException(99L));

        // Act + Assert
        assertThrows(CandidateNotFoundException.class, () -> assessmentService.assessAllJobs(99L));
        verify(jobService, never()).findAll(any());
    }
}
