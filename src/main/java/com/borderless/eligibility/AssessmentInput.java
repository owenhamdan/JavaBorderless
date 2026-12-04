package com.borderless.eligibility;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

final class AssessmentInput {
    private AssessmentInput() {}

    static String normalize(String value, String field) {
        String normalized = Objects.requireNonNull(value, field).strip();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return normalized.toLowerCase(Locale.ROOT);
    }

    static Set<String> normalize(Set<String> values, String field) {
        return Objects.requireNonNull(values, field).stream()
                .map(value -> normalize(value, field + " entry"))
                .collect(Collectors.toUnmodifiableSet());
    }
}
