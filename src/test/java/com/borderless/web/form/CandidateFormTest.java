package com.borderless.web.form;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.borderless.dto.CreateCandidateRequest;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CandidateFormTest {

    @Test
    void toRequest_turnsTheTextBoxesIntoTheApiRequest() {
        // Arrange
        CandidateForm form = new CandidateForm();
        form.setFullName("Ana Silva");
        form.setCitizenship("PT");
        form.setWorkRights("PT, ES");
        form.setVisaPathways("GB");
        form.setSkills("Java, SQL");

        // Act
        CreateCandidateRequest request = form.toRequest();

        // Assert
        assertEquals(new CreateCandidateRequest(
                "Ana Silva", "PT", Set.of("PT", "ES"), Set.of("GB"), Set.of("Java", "SQL")), request);
    }

    @Test
    void toRequest_sendsEmptyLists_whenTheListBoxesAreLeftEmpty() {
        // Arrange
        CandidateForm form = new CandidateForm();
        form.setFullName("Ana Silva");
        form.setCitizenship("PT");

        // Act
        CreateCandidateRequest request = form.toRequest();

        // Assert
        assertEquals(Set.of(), request.workRights());
        assertEquals(Set.of(), request.visaPathways());
        assertEquals(Set.of(), request.skills());
    }

    @Test
    void toRequest_passesNameAndCitizenshipExactlyAsTyped_soValidationSeesTheRealInput() {
        // Arrange
        CandidateForm form = new CandidateForm();
        form.setFullName("  ");
        form.setCitizenship("Spain");

        // Act
        CreateCandidateRequest request = form.toRequest();

        // Assert
        assertEquals("  ", request.fullName());
        assertEquals("Spain", request.citizenship());
    }

    @Test
    void aNewFormStartsEmpty() {
        CandidateForm form = new CandidateForm();

        assertEquals("", form.getFullName());
        assertEquals("", form.getCitizenship());
        assertEquals("", form.getWorkRights());
        assertEquals("", form.getVisaPathways());
        assertEquals("", form.getSkills());
    }

    @Test
    void theFormKeepsExactlyWhatWasTyped_soThePageCanShowItAgainAfterAnError() {
        CandidateForm form = new CandidateForm();
        form.setFullName(" Ana Silva ");
        form.setCitizenship("Portugal");
        form.setWorkRights("PT, Spain");
        form.setVisaPathways("GB,");
        form.setSkills("Java,  SQL");

        assertEquals(" Ana Silva ", form.getFullName());
        assertEquals("Portugal", form.getCitizenship());
        assertEquals("PT, Spain", form.getWorkRights());
        assertEquals("GB,", form.getVisaPathways());
        assertEquals("Java,  SQL", form.getSkills());
    }
}
