package com.borderless.dto;

import com.borderless.persistence.CandidateProfile;

import java.util.List;

/** JSON view of a candidate. Lists are sorted so the output is always in the same order. */
public record CandidateResponse(
        Long id,
        String fullName,
        String citizenship,
        List<String> workRights,
        List<String> visaPathways,
        List<String> skills) {

    public static CandidateResponse from(CandidateProfile profile) {
        return new CandidateResponse(
                profile.getId(),
                profile.getFullName(),
                profile.getCitizenship(),
                profile.getWorkRights().stream().sorted().toList(),
                profile.getVisaPathways().stream().sorted().toList(),
                profile.getSkills().stream().sorted().toList());
    }
}
