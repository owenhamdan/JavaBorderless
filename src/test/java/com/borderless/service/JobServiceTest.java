package com.borderless.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.borderless.dto.CreateJobRequest;
import com.borderless.exception.DuplicateResourceException;
import com.borderless.exception.JobNotFoundException;
import com.borderless.persistence.JobPosting;
import com.borderless.persistence.JobPostingRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobPostingRepository repository;

    @InjectMocks
    private JobService jobService;

    @Test
    void findAll_returnsEveryJob_whenNoCountryIsGiven() {
        // Arrange
        List<JobPosting> stored = List.of(TestData.job(1L, "Junior Java Developer", "ES", true, Set.of()));
        when(repository.findAll(Sort.by("id"))).thenReturn(stored);

        // Act
        List<JobPosting> result = jobService.findAll(null);

        // Assert
        assertEquals(stored, result);
        verify(repository, never()).findByCountryIgnoreCase(anyString());
    }

    @Test
    void findAll_returnsEveryJob_whenCountryIsBlank() {
        // Arrange
        when(repository.findAll(Sort.by("id"))).thenReturn(List.of());

        // Act
        jobService.findAll("   ");

        // Assert
        verify(repository).findAll(Sort.by("id"));
        verify(repository, never()).findByCountryIgnoreCase(anyString());
    }

    @Test
    void findAll_filtersByTrimmedCountry_whenCountryIsGiven() {
        // Arrange
        List<JobPosting> inSpain = List.of(TestData.job(1L, "Junior Java Developer", "ES", true, Set.of()));
        when(repository.findByCountryIgnoreCase("es")).thenReturn(inSpain);

        // Act
        List<JobPosting> result = jobService.findAll(" es ");

        // Assert
        assertEquals(inSpain, result);
    }

    @Test
    void findById_throwsJobNotFound_whenIdIsUnknown() {
        // Arrange
        when(repository.findById(42L)).thenReturn(Optional.empty());

        // Act + Assert
        JobNotFoundException ex = assertThrows(JobNotFoundException.class, () -> jobService.findById(42L));
        assertEquals("Job with id 42 was not found", ex.getMessage());
    }

    @Test
    void create_savesJobWithCleanedFields() {
        // Arrange
        CreateJobRequest request = new CreateJobRequest(
                " Java Intern ", " Lisbon Labs ", "pt", false, Set.of(" Java "));
        when(repository.findByTitle("Java Intern")).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(JobPosting.class))).thenAnswer(call -> call.getArgument(0));

        // Act
        JobPosting result = jobService.create(request);

        // Assert
        assertEquals("Java Intern", result.getTitle());
        assertEquals("Lisbon Labs", result.getEmployer());
        assertEquals("PT", result.getCountry());
        assertEquals(false, result.isSponsors());
        assertEquals(Set.of("Java"), result.getRequiredSkills());
    }

    @Test
    void create_throwsDuplicate_whenTitleAlreadyExists() {
        // Arrange
        JobPosting existing = TestData.job(1L, "Data Analyst", "GB", false, Set.of());
        when(repository.findByTitle("Data Analyst")).thenReturn(Optional.of(existing));
        CreateJobRequest request = new CreateJobRequest("Data Analyst", "Other Ltd", "ES", true, null);

        // Act + Assert
        assertThrows(DuplicateResourceException.class, () -> jobService.create(request));
        verify(repository, never()).saveAndFlush(any());
    }
}
