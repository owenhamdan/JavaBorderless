package com.borderless.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * JSON body for POST /api/candidates.
 * Country codes are two letters, for example "ES" or "gb".
 * The three lists are optional; a missing list means "none".
 */
public record CreateCandidateRequest(
        @NotBlank @Size(max = 100)
        String fullName,

        @NotBlank @Pattern(regexp = CountryCode.REGEX, message = CountryCode.MESSAGE)
        String citizenship,

        Set<@NotBlank @Pattern(regexp = CountryCode.REGEX, message = CountryCode.MESSAGE) String> workRights,

        Set<@NotBlank @Pattern(regexp = CountryCode.REGEX, message = CountryCode.MESSAGE) String> visaPathways,

        Set<@NotBlank @Size(max = 50) String> skills) {
}
