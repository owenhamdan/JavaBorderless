package com.borderless.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReasonViewTest {

    @Test
    void parse_splitsTheRuleNameFromItsMessage() {
        ReasonView reason = ReasonView.parse("Sponsorship: The employer offers sponsorship for this job.");

        assertEquals("Sponsorship", reason.rule());
        assertEquals("The employer offers sponsorship for this job.", reason.message());
        assertTrue(reason.hasRule());
    }

    @Test
    void parse_splitsOnlyAtTheFirstSeparator() {
        ReasonView reason = ReasonView.parse("Qualifications: Missing required skills: git, sql.");

        assertEquals("Qualifications", reason.rule());
        assertEquals("Missing required skills: git, sql.", reason.message());
    }

    @Test
    void parse_keepsTheWholeText_whenACustomRuleWritesNoRuleName() {
        ReasonView reason = ReasonView.parse("Requirement failed.");

        assertEquals("", reason.rule());
        assertEquals("Requirement failed.", reason.message());
        assertFalse(reason.hasRule());
    }

    @Test
    void parse_doesNotInventARule_whenTheSeparatorIsAtTheStartOrTheEnd() {
        assertEquals(new ReasonView("", ": no rule name"), ReasonView.parse(": no rule name"));
        assertEquals(new ReasonView("", "Trailing:"), ReasonView.parse("Trailing: "));
    }

    @Test
    void parse_trimsSurroundingSpaces() {
        assertEquals(new ReasonView("Rule", "Message."), ReasonView.parse("  Rule: Message.  "));
    }

    @Test
    void parse_rejectsAMissingReason() {
        assertThrows(NullPointerException.class, () -> ReasonView.parse(null));
    }
}
