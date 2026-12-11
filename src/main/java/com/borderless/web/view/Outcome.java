package com.borderless.web.view;

import com.borderless.eligibility.Status;

/**
 * How each engine {@link Status} is shown to a person: the words, the symbol and the
 * CSS class that picks its colour. The engine decides the status; this enum only presents it.
 *
 * <p>The constants are declared from best to worst, so sorting by outcome lists
 * eligible results first.
 */
public enum Outcome {

    ELIGIBLE("Eligible", "✓", "eligible", "Meets every requirement for this job."),
    CONDITIONAL("Conditionally eligible", "!", "conditional", "Subject to visa approval."),
    INELIGIBLE("Ineligible", "×", "ineligible", "Does not meet the requirements for this job.");

    private final String label;
    private final String symbol;
    private final String cssClass;
    private final String summary;

    Outcome(String label, String symbol, String cssClass, String summary) {
        this.label = label;
        this.symbol = symbol;
        this.cssClass = cssClass;
        this.summary = summary;
    }

    /** No default branch: if the engine ever gains a new status, this stops compiling until it is handled. */
    public static Outcome of(Status status) {
        return switch (status) {
            case ELIGIBLE -> ELIGIBLE;
            case CONDITIONAL -> CONDITIONAL;
            case INELIGIBLE -> INELIGIBLE;
        };
    }

    public String getLabel() {
        return label;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getCssClass() {
        return cssClass;
    }

    public String getSummary() {
        return summary;
    }
}
