package com.borderless.web.form;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.NotReadablePropertyException;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;

import java.lang.annotation.Annotation;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Checks a form with the validation rules that are written on the API's request DTOs.
 *
 * <p>The rules live in one place (the DTOs), so the web pages can never accept something
 * the REST API would refuse. Each problem is attached to the form field with the same name,
 * which is how the page knows where to show the message.
 */
@Component
public class FormValidator {

    private final Validator validator;

    public FormValidator(Validator validator) {
        this.validator = validator;
    }

    /**
     * Builds the request from the form, validates it and records every problem in {@code errors}.
     *
     * @return the request, ready to pass to a service when {@code errors} has no errors
     */
    public <R> R validate(RequestForm<R> form, Errors errors) {
        R request = form.toRequest();
        messagesByField(validator.validate(request)).forEach((field, messages) ->
                messages.forEach(message -> addError(errors, field, message)));
        return request;
    }

    /** Groups the messages by field. Sorted, so the page always lists them in the same order. */
    private static <R> Map<String, Set<String>> messagesByField(Set<ConstraintViolation<R>> violations) {
        Map<String, Set<String>> messages = new TreeMap<>();
        Map<String, Set<String>> missingValueMessages = new TreeMap<>();
        for (ConstraintViolation<R> violation : violations) {
            String field = fieldName(violation.getPropertyPath());
            Map<String, Set<String>> target = isMissingValue(violation) ? missingValueMessages : messages;
            target.computeIfAbsent(field, key -> new TreeSet<>()).add(describe(violation));
        }
        // An empty field only needs "must not be blank", not every other rule it also breaks.
        messages.putAll(missingValueMessages);
        return messages;
    }

    /** The form field is the first step of the path: "workRights[].&lt;element&gt;" belongs to workRights. */
    private static String fieldName(Path path) {
        return path.iterator().next().getName();
    }

    private static boolean isMissingValue(ConstraintViolation<?> violation) {
        Class<? extends Annotation> rule = violation.getConstraintDescriptor().getAnnotation().annotationType();
        return isWholeField(violation.getPropertyPath()) && (rule == NotBlank.class || rule == NotNull.class);
    }

    /** For a bad entry in a list, name the entry: "'Germany' must be a two-letter country code". */
    private static String describe(ConstraintViolation<?> violation) {
        if (isWholeField(violation.getPropertyPath())) {
            return violation.getMessage();
        }
        return "'" + violation.getInvalidValue() + "' " + violation.getMessage();
    }

    private static boolean isWholeField(Path path) {
        int steps = 0;
        for (Path.Node ignored : path) {
            steps++;
        }
        return steps == 1;
    }

    private static void addError(Errors errors, String field, String message) {
        try {
            errors.rejectValue(field, "invalid", message);
        } catch (NotReadablePropertyException ex) {
            // The request has a rule for a field the form does not show. Report it for the whole form.
            errors.reject("invalid", field + ": " + message);
        }
    }
}
