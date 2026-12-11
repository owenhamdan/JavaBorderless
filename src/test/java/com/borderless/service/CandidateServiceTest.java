package com.borderless.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.borderless.dto.CreateCandidateRequest;
import com.borderless.exception.CandidateNotFoundException;
import com.borderless.exception.DuplicateResourceException;
import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.CandidateProfileRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class CandidateServiceTest {

    @Mock
    private CandidateProfileRepository repository;

    @InjectMocks
    private CandidateService candidateService;

    @Test
    void findAll_returnsCandidatesSortedById() {
        // Arrange
        List<CandidateProfile> stored = List.of(
                TestData.candidate(1L, "Lucia Martin", Set.of(), Set.of(), Set.of()),
                TestData.candidate(2L, "Diego Ramirez", Set.of(), Set.of(), Set.of()));
        when(repository.findAll(Sort.by("id"))).thenReturn(stored);

        // Act
        List<CandidateProfile> result = candidateService.findAll();

        // Assert
        assertEquals(stored, result);
    }

    @Test
    void findById_returnsCandidate_whenIdExists() {
        // Arrange
        CandidateProfile lucia = TestData.candidate(1L, "Lucia Martin", Set.of(), Set.of(), Set.of());
        when(repository.findById(1L)).thenReturn(Optional.of(lucia));

        // Act
        CandidateProfile result = candidateService.findById(1L);

        // Assert
        assertSame(lucia, result);
    }

    @Test
    void findById_throwsCandidateNotFound_whenIdIsUnknown() {
        // Arrange
        when(repository.findById(42L)).thenReturn(Optional.empty());

        // Act + Assert
        CandidateNotFoundException ex = assertThrows(CandidateNotFoundException.class,
                () -> candidateService.findById(42L));
        assertEquals("Candidate with id 42 was not found", ex.getMessage());
    }

    @Test
    void create_cleansInputBeforeSaving() {
        // Arrange
        CreateCandidateRequest request = new CreateCandidateRequest(
                "  Ana Silva ", " pt ", Set.of("pt"), Set.of(" es"), Set.of(" Java "));
        when(repository.findByFullName("Ana Silva")).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(CandidateProfile.class))).thenAnswer(call -> call.getArgument(0));
        ArgumentCaptor<CandidateProfile> saved = ArgumentCaptor.forClass(CandidateProfile.class);

        // Act
        candidateService.create(request);

        // Assert
        verify(repository).saveAndFlush(saved.capture());
        assertEquals("Ana Silva", saved.getValue().getFullName());
        assertEquals("PT", saved.getValue().getCitizenship());
        assertEquals(Set.of("PT"), saved.getValue().getWorkRights());
        assertEquals(Set.of("ES"), saved.getValue().getVisaPathways());
        assertEquals(Set.of("Java"), saved.getValue().getSkills());
    }

    @Test
    void create_treatsMissingListsAsEmpty() {
        // Arrange
        CreateCandidateRequest request = new CreateCandidateRequest("Ana Silva", "PT", null, null, null);
        when(repository.findByFullName("Ana Silva")).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(CandidateProfile.class))).thenAnswer(call -> call.getArgument(0));

        // Act
        CandidateProfile result = candidateService.create(request);

        // Assert
        assertEquals(Set.of(), result.getWorkRights());
        assertEquals(Set.of(), result.getVisaPathways());
        assertEquals(Set.of(), result.getSkills());
    }

    @Test
    void create_throwsDuplicate_whenFullNameAlreadyExists() {
        // Arrange
        CandidateProfile existing = TestData.candidate(1L, "Lucia Martin", Set.of(), Set.of(), Set.of());
        when(repository.findByFullName("Lucia Martin")).thenReturn(Optional.of(existing));
        CreateCandidateRequest request = new CreateCandidateRequest(" Lucia Martin ", "ES", null, null, null);

        // Act + Assert
        DuplicateResourceException ex = assertThrows(DuplicateResourceException.class,
                () -> candidateService.create(request));
        assertEquals("Candidate with full name 'Lucia Martin' already exists", ex.getMessage());
        verify(repository, never()).saveAndFlush(any());
    }
}
