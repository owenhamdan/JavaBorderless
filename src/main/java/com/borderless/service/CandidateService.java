package com.borderless.service;

import com.borderless.dto.CreateCandidateRequest;
import com.borderless.exception.CandidateNotFoundException;
import com.borderless.exception.DuplicateResourceException;
import com.borderless.persistence.CandidateProfile;
import com.borderless.persistence.CandidateProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CandidateService {

    private final CandidateProfileRepository candidates;

    public CandidateService(CandidateProfileRepository candidates) {
        this.candidates = candidates;
    }

    @Transactional(readOnly = true)
    public List<CandidateProfile> findAll() {
        return candidates.findAll(Sort.by("id"));
    }

    @Transactional(readOnly = true)
    public CandidateProfile findById(Long id) {
        return candidates.findById(id)
                .orElseThrow(() -> new CandidateNotFoundException(id));
    }

    /**
     * Saves a new candidate. The full name must be unique,
     * because the repository looks candidates up by name.
     */
    @Transactional
    public CandidateProfile create(CreateCandidateRequest request) {
        String fullName = request.fullName().strip();
        if (candidates.findByFullName(fullName).isPresent()) {
            throw new DuplicateResourceException("Candidate", "full name", fullName);
        }
        CandidateProfile profile = new CandidateProfile(
                fullName,
                InputCleaner.countryCode(request.citizenship()),
                InputCleaner.countryCodes(request.workRights()),
                InputCleaner.countryCodes(request.visaPathways()),
                InputCleaner.skills(request.skills()));
        try {
            return candidates.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            if (DuplicateResourceException.isUniqueViolation(ex)) {
                throw new DuplicateResourceException("Candidate", "full name", fullName);
            }
            throw ex;
        }
    }
}
