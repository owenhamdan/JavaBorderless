package com.borderless.web.error;

import com.borderless.exception.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Handles addresses that no controller answers, such as a mistyped link.
 *
 * <p>Under {@code /api} the caller is a program, so the answer stays the JSON error from
 * {@link GlobalExceptionHandler}. Anywhere else the caller is a person, who gets the
 * "page not found" page instead.
 */
@ControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class UnknownPageHandler extends ErrorPageSupport {

    private static final String API_ROOT = "/api";

    private final GlobalExceptionHandler apiErrors;

    public UnknownPageHandler(GlobalExceptionHandler apiErrors) {
        this.apiErrors = apiErrors;
    }

    /** Returns a JSON error for API addresses and an HTML page for everything else. */
    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleUnknownAddress(NoResourceFoundException ex, HttpServletRequest request) {
        if (isApiRequest(request)) {
            return apiErrors.handleUnexpected(ex, request);
        }
        return errorPage(HttpStatus.NOT_FOUND, "This page does not exist",
                "Check the address, or start again from the home page.");
    }

    private static boolean isApiRequest(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.equals(API_ROOT) || path.startsWith(API_ROOT + "/");
    }
}
