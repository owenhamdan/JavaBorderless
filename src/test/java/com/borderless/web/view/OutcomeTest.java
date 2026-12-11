package com.borderless.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.borderless.eligibility.Status;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class OutcomeTest {

    @ParameterizedTest
    @CsvSource({
            "ELIGIBLE,    Eligible,               eligible",
            "CONDITIONAL, Conditionally eligible, conditional",
            "INELIGIBLE,  Ineligible,             ineligible"
    })
    void of_givesEachStatusItsOwnWordsAndStyle(Status status, String label, String cssClass) {
        Outcome outcome = Outcome.of(status);

        assertEquals(label, outcome.getLabel());
        assertEquals(cssClass, outcome.getCssClass());
    }

    @ParameterizedTest
    @EnumSource(Status.class)
    void of_coversEveryStatusTheEngineCanReturn(Status status) {
        Outcome outcome = Outcome.of(status);

        assertEquals(status.name(), outcome.name());
        assertFalse(outcome.getSymbol().isBlank());
        assertFalse(outcome.getSummary().isBlank());
    }

    @Test
    void conditionalSummaryUsesTheWordingFromTheProjectBrief() {
        assertEquals("Subject to visa approval.", Outcome.CONDITIONAL.getSummary());
    }

    @Test
    void outcomesAreOrderedFromBestToWorst() {
        assertTrue(Outcome.ELIGIBLE.compareTo(Outcome.CONDITIONAL) < 0);
        assertTrue(Outcome.CONDITIONAL.compareTo(Outcome.INELIGIBLE) < 0);
    }

    @Test
    void noTwoOutcomesLookTheSame() {
        Set<String> symbols = new HashSet<>();
        Set<String> cssClasses = new HashSet<>();
        Arrays.stream(Outcome.values()).forEach(outcome -> {
            symbols.add(outcome.getSymbol());
            cssClasses.add(outcome.getCssClass());
        });

        assertEquals(Outcome.values().length, symbols.size());
        assertEquals(Outcome.values().length, cssClasses.size());
    }
}
