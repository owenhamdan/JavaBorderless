package com.borderless.web.form;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Reads a text box that holds several values, for example "ES, PT" or "Java, SQL".
 * Values are separated by commas. Spaces around a value and empty values are ignored.
 */
final class ListInput {

    private ListInput() {
    }

    static Set<String> parse(String text) {
        if (text == null) {
            return Set.of();
        }
        return Arrays.stream(text.split(","))
                .map(String::strip)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
