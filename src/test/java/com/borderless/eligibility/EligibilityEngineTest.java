package com.borderless.eligibility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class EligibilityEngineTest {
    private final EligibilityEngine engine = new EligibilityEngine();

    @Test
    void existingWorkRightsAllowEligibleOutcomeWithoutSponsorship() {
        var candidate = new Candidate("CA", Set.of(" gb "), Set.of(), Set.of(" Java "));
        var result = engine.assess(candidate, new JobOpportunity("GB", false, Set.of("JAVA")));

        assertEquals(Status.ELIGIBLE, result.getStatus());
        assertTrue(result.getReasons().get(1).contains("sponsorship unnecessary"));
    }

    @Test
    void sponsorshipAndVisaPathwayRemainConditionalUntilApproval() {
        var candidate = new Candidate("CA", Set.of(), Set.of("GB"), Set.of("Java"));
        var result = engine.assess(candidate, new JobOpportunity("GB", true, Set.of("Java")));

        assertEquals(Status.CONDITIONAL, result.getStatus());
        assertEquals(List.of(
                "Work authorization: A visa pathway is recorded for GB. Visa approval is required.",
                "Sponsorship: The employer offers sponsorship for this job.",
                "Qualifications: The candidate meets the job's skill requirements."
        ), result.getReasons());
    }

    @Test
    void visaPathwayWithoutEmployerSponsorshipIsIneligible() {
        var candidate = new Candidate("CA", Set.of(), Set.of("GB"), Set.of());
        var result = engine.assess(candidate, new JobOpportunity("GB", false, Set.of()));

        assertEquals(Status.INELIGIBLE, result.getStatus());
        assertTrue(result.getReasons().get(1).contains("required sponsorship"));
    }

    @Test
    void sponsorshipCannotReplaceACountrySpecificPathwayOrWorkRight() {
        var candidate = new Candidate("GB", Set.of("CA"), Set.of("US"), Set.of());
        var result = engine.assess(candidate, new JobOpportunity("GB", true, Set.of()));

        assertEquals(Status.INELIGIBLE, result.getStatus());
        assertTrue(result.getReasons().get(0).contains("No existing work rights or visa pathway"));
    }

    @Test
    void missingSkillsOverrideConditionalAuthorizationAndAreListedInOrder() {
        var candidate = new Candidate("CA", Set.of(), Set.of("GB"), Set.of("Java"));
        var result = engine.assess(candidate, new JobOpportunity("GB", true, Set.of("SQL", "Git", "Java")));

        assertEquals(Status.INELIGIBLE, result.getStatus());
        assertEquals(3, result.getReasons().size());
        assertEquals("Qualifications: Missing required skills: git, sql.", result.getReasons().get(2));
    }

    @Test
    void customRulesRunInOrderAndCannotClearAnEarlierFailure() {
        EligibilityRule reject = (candidate, job) ->
                new EligibilityResult(Status.INELIGIBLE, List.of("Requirement failed."));
        EligibilityRule conditional = (candidate, job) ->
                new EligibilityResult(Status.CONDITIONAL, List.of("Review pending."));
        var customEngine = new EligibilityEngine(List.of(reject, conditional));
        var candidate = new Candidate("CA", Set.of(), Set.of(), Set.of());
        var result = customEngine.assess(candidate, new JobOpportunity("GB", false, Set.of()));

        assertEquals(Status.INELIGIBLE, result.getStatus());
        assertEquals(List.of("Requirement failed.", "Review pending."), result.getReasons());
    }

    @Test
    void inputsAreSnapshottedAndResultReasonsAreImmutable() {
        var rights = new HashSet<>(Set.of("GB"));
        var candidate = new Candidate("CA", rights, Set.of(), Set.of());
        rights.clear();
        var result = engine.assess(candidate, new JobOpportunity("GB", false, Set.of()));

        assertEquals(Status.ELIGIBLE, result.getStatus());
        assertThrows(UnsupportedOperationException.class, () -> result.getReasons().clear());
    }

    @Test
    void invalidInputAndEmptyRuleConfigurationsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new EligibilityEngine(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new JobOpportunity(" ", false, Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new Candidate("CA", Set.of(), Set.of(" "), Set.of()));
    }
}
