package com.borderless.web.error;

import com.borderless.exception.ResourceNotFoundException;
import com.borderless.web.AssessmentPageController;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

/**
 * Handles exceptions thrown by the page controllers and answers with an HTML page.
 *
 * <p>It only applies to controllers in {@code com.borderless.web} and runs before
 * {@code GlobalExceptionHandler}, which keeps answering the REST API in JSON.
 * A person in a browser therefore never sees raw JSON or a stack trace.
 */
@ControllerAdvice(basePackageClasses = AssessmentPageController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PageExceptionHandler extends ErrorPageSupport {

    private static final Logger log = LoggerFactory.getLogger(PageExceptionHandler.class);

    /** A link to a candidate or job that does not exist: 404. */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ModelAndView handleNotFound(ResourceNotFoundException ex) {
        return errorPage(HttpStatus.NOT_FOUND, "We could not find that record", ex.getMessage() + ".");
    }

    /** An address with a value of the wrong type, for example /candidates/abc: 400. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return errorPage(HttpStatus.BAD_REQUEST, "That address is not valid",
                "'" + ex.getValue() + "' is not a valid value for " + ex.getName() + ".");
    }

    /** Stored data the engine refuses to assess, for example a blank country code: 400. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ModelAndView handleIllegalArgument(IllegalArgumentException ex) {
        return errorPage(HttpStatus.BAD_REQUEST, "This check could not be run", ex.getMessage() + ".");
    }

    /** Anything else. The details go to the server log, never to the page. */
    @ExceptionHandler(Exception.class)
    public ModelAndView handleUnexpected(Exception ex, HttpServletRequest request) {
        // Spring's own web errors (wrong method, missing parameter...) carry their status. Keep it.
        if (ex instanceof ErrorResponse springError) {
            HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
            return errorPage(status, "That request could not be handled", status.getReasonPhrase() + ".");
        }
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return errorPage(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong on our side",
                "The problem has been logged. Go back and try again.");
    }
}
