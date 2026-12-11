package com.borderless.web.view;

import java.util.Objects;

/**
 * One line of the explanation, split so the page can show which rule said what.
 * The engine writes reasons as "Rule name: message". A reason without a rule name
 * (a custom rule may write one) keeps its whole text as the message.
 */
public record ReasonView(String rule, String message) {

    private static final String SEPARATOR = ": ";

    public static ReasonView parse(String reason) {
        String text = Objects.requireNonNull(reason, "reason").strip();
        int split = text.indexOf(SEPARATOR);
        // The text is stripped, so it cannot end with the separator: something always follows it.
        if (split <= 0) {
            return new ReasonView("", text);
        }
        return new ReasonView(text.substring(0, split), text.substring(split + SEPARATOR.length()));
    }

    public boolean hasRule() {
        return !rule.isEmpty();
    }
}
