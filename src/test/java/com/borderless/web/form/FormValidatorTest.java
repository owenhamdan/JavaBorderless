package com.borderless.web.form;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.borderless.dto.CreateCandidateRequest;
import com.borderless.dto.CreateJobRequest;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

/**
 * Unit tests for FormValidator. A real Bean Validation validator is used, without Spring,
 * so these tests prove the forms follow the rules written on the API's request DTOs.
 */
class FormValidatorTest {

    private static final String COUNTRY_MESSAGE = "must be a two-letter country code, for example ES";

    private static ValidatorFactory factory;
    private static FormValidator formValidator;

    @BeforeAll
    static void createValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        formValidator = new FormValidator(factory.getValidator());
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    void validate_reportsNothingAndReturnsTheRequest_whenTheFormIsValid() {
        // Arrange
        CandidateForm form = candidateForm("Ana Silva", "pt", "PT, ES", "GB", "Java");
        BindingResult errors = errorsFor(form);

        // Act
        CreateCandidateRequest request = formValidator.validate(form, errors);

        // Assert
        assertFalse(errors.hasErrors());
        assertEquals("Ana Silva", request.fullName());
        assertEquals(Set.of("PT", "ES"), request.workRights());
    }

    @Test
    void validate_marksEachInvalidField() {
        // Arrange
        CandidateForm form = candidateForm("Ana Silva", "Spain", "", "", "");
        BindingResult errors = errorsFor(form);

        // Act
        formValidator.validate(form, errors);

        // Assert
        assertEquals(1, errors.getErrorCount());
        assertEquals(List.of(COUNTRY_MESSAGE), messages(errors, "citizenship"));
    }

    @Test
    void validate_saysOnlyMustNotBeBlank_whenARequiredFieldIsEmpty() {
        // Arrange: an empty citizenship breaks both "not blank" and "two-letter code".
        CandidateForm form = candidateForm("", "", "", "", "");
        BindingResult errors = errorsFor(form);

        // Act
        formValidator.validate(form, errors);

        // Assert
        assertEquals(List.of("must not be blank"), messages(errors, "fullName"));
        assertEquals(List.of("must not be blank"), messages(errors, "citizenship"));
    }

    @Test
    void validate_namesTheBadEntry_whenOneValueInAListIsInvalid() {
        // Arrange
        CandidateForm form = candidateForm("Ana Silva", "PT", "ES, Germany", "", "");
        BindingResult errors = errorsFor(form);

        // Act
        formValidator.validate(form, errors);

        // Assert
        assertEquals(List.of("'Germany' " + COUNTRY_MESSAGE), messages(errors, "workRights"));
        assertTrue(messages(errors, "visaPathways").isEmpty());
    }

    @Test
    void validate_listsEveryBadEntryInTheSameOrderEachTime() {
        // Arrange
        CandidateForm form = candidateForm("Ana Silva", "PT", "", "Spain, France", "");
        BindingResult errors = errorsFor(form);

        // Act
        formValidator.validate(form, errors);

        // Assert
        assertEquals(List.of("'France' " + COUNTRY_MESSAGE, "'Spain' " + COUNTRY_MESSAGE),
                messages(errors, "visaPathways"));
    }

    @Test
    void validate_rejectsANameLongerThanTheApiAllows() {
        // Arrange
        CandidateForm form = candidateForm("x".repeat(101), "PT", "", "", "");
        BindingResult errors = errorsFor(form);

        // Act
        formValidator.validate(form, errors);

        // Assert
        assertEquals(1, messages(errors, "fullName").size());
    }

    @Test
    void validate_worksForAnyRequestForm_notOnlyCandidates() {
        // Arrange
        JobForm form = new JobForm();
        form.setTitle(" ");
        form.setEmployer("Lisbon Labs");
        form.setCountry("Portugal");
        BindingResult errors = new BeanPropertyBindingResult(form, "jobForm");

        // Act
        CreateJobRequest request = formValidator.validate(form, errors);

        // Assert
        assertEquals(List.of("must not be blank"), messages(errors, "title"));
        assertEquals(List.of(COUNTRY_MESSAGE), messages(errors, "country"));
        assertTrue(messages(errors, "employer").isEmpty());
        assertEquals("Lisbon Labs", request.employer());
    }

    @Test
    void validate_reportsAProblemForTheWholeForm_whenTheRequestHasARuleForAFieldTheFormDoesNotShow() {
        // Arrange
        RequestForm<RequestWithExtraField> form = () -> new RequestWithExtraField("");
        BindingResult errors = new BeanPropertyBindingResult(form, "form");

        // Act
        formValidator.validate(form, errors);

        // Assert
        assertEquals(List.of("hiddenField: must not be blank"),
                errors.getGlobalErrors().stream().map(ObjectError::getDefaultMessage).toList());
    }

    private record RequestWithExtraField(@NotBlank String hiddenField) {
    }

    private static CandidateForm candidateForm(String fullName, String citizenship, String workRights,
                                               String visaPathways, String skills) {
        CandidateForm form = new CandidateForm();
        form.setFullName(fullName);
        form.setCitizenship(citizenship);
        form.setWorkRights(workRights);
        form.setVisaPathways(visaPathways);
        form.setSkills(skills);
        return form;
    }

    private static BindingResult errorsFor(CandidateForm form) {
        return new BeanPropertyBindingResult(form, "candidateForm");
    }

    private static List<String> messages(BindingResult errors, String field) {
        return errors.getFieldErrors(field).stream().map(FieldError::getDefaultMessage).toList();
    }
}
