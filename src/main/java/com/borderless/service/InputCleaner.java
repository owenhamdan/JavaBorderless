package com.borderless.service;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tidies user input before it is saved, so stored data looks like the seed data:
 * country codes in upper case ("es" becomes "ES") and no extra spaces.
 * Missing lists become empty sets.
 */
final class InputCleaner {

    private InputCleaner() {
    }

    static String countryCode(String code) {
        return code.strip().toUpperCase(Locale.ROOT);
    }

    static Set<String> countryCodes(Set<String> codes) {
        if (codes == null) {
            return Set.of();
        }
        return codes.stream().map(InputCleaner::countryCode).collect(Collectors.toSet());
    }

    static Set<String> skills(Set<String> skills) {
        if (skills == null) {
            return Set.of();
        }
        return skills.stream().map(String::strip).collect(Collectors.toSet());
    }
}
