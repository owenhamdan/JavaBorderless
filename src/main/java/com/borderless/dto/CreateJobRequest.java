package com.borderless.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * JSON body for POST /api/jobs.
 * requiredSkills is optional; a missing list means the job needs no specific skills.
 */
public record CreateJobRequest(
        @NotBlank @Size(max = 100)
        String title,

        @NotBlank @Size(max = 100)
        String employer,

        @NotBlank @Pattern(regexp = CountryCode.REGEX, message = CountryCode.MESSAGE)
        String country,

        @NotNull
        Boolean sponsors,

        Set<@NotBlank @Size(max = 50) String> requiredSkills) {
}
