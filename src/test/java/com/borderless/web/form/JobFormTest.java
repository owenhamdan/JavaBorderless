package com.borderless.web.form;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.borderless.dto.CreateJobRequest;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JobFormTest {

    @Test
    void toRequest_turnsTheFormIntoTheApiRequest() {
        // Arrange
        JobForm form = new JobForm();
        form.setTitle("Java Intern");
        form.setEmployer("Lisbon Labs");
        form.setCountry("PT");
        form.setSponsors(true);
        form.setRequiredSkills("Java, Git");

        // Act
        CreateJobRequest request = form.toRequest();

        // Assert
        assertEquals(new CreateJobRequest("Java Intern", "Lisbon Labs", "PT", true, Set.of("Java", "Git")), request);
    }

    @Test
    void toRequest_saysNoSponsorship_whenTheBoxIsNotTicked() {
        // Arrange
        JobForm form = new JobForm();
        form.setTitle("Java Intern");
        form.setEmployer("Lisbon Labs");
        form.setCountry("PT");

        // Act
        CreateJobRequest request = form.toRequest();

        // Assert: sponsors is never null, so the API's "sponsors is required" rule is always met.
        assertEquals(Boolean.FALSE, request.sponsors());
        assertEquals(Set.of(), request.requiredSkills());
    }

    @Test
    void aNewFormStartsEmptyAndWithoutSponsorship() {
        JobForm form = new JobForm();

        assertEquals("", form.getTitle());
        assertEquals("", form.getEmployer());
        assertEquals("", form.getCountry());
        assertEquals("", form.getRequiredSkills());
        assertFalse(form.isSponsors());
    }

    @Test
    void theFormKeepsExactlyWhatWasTyped_soThePageCanShowItAgainAfterAnError() {
        JobForm form = new JobForm();
        form.setTitle(" Java Intern ");
        form.setEmployer("Lisbon Labs");
        form.setCountry("Portugal");
        form.setSponsors(true);
        form.setRequiredSkills("Java,  Git,");

        assertEquals(" Java Intern ", form.getTitle());
        assertEquals("Lisbon Labs", form.getEmployer());
        assertEquals("Portugal", form.getCountry());
        assertTrue(form.isSponsors());
        assertEquals("Java,  Git,", form.getRequiredSkills());
    }
}
