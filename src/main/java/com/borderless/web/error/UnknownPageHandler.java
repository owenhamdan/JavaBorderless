package com.borderless.web.error;

import com.borderless.exception.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Handles requests that no controller method answers: a mistyped link, or a real address
 * used in a way it does not support.
 *
 * <p>Spring raises these errors before it has chosen a controller, so
 * {@link PageExceptionHandler}, which only watches the page controllers, never sees them.
 * Under {@code /api} the caller is a program, so the answer stays the JSON error from
 * {@link GlobalExceptionHandler}. Anywhere else the caller is a person, who gets an HTML
 * error page instead.
 */
@ControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class UnknownPageHandler extends ErrorPageSupport {

    private static final String API_ROOT = "/api";

    private final GlobalExceptionHandler apiErrors;

    public UnknownPageHandler(GlobalExceptionHandler apiErrors) {
        this.apiErrors = apiErrors;
    }

    /** An address nothing answers: JSON 404 under /api, the "page not found" page elsewhere. */
    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleUnknownAddress(NoResourceFoundException ex, HttpServletRequest request) {
        if (isApiRequest(request)) {
            return apiErrors.handleUnexpected(ex, request);
        }
        return errorPage(HttpStatus.NOT_FOUND, "This page does not exist",
                "Check the address, or start again from the home page.");
    }

    /**
     * A real address called with a method it does not accept, for example DELETE /candidates/1:
     * JSON 405 under /api, an HTML 405 page elsewhere. The Allow header lists what does work.
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Object handleWrongMethod(HttpRequestMethodNotSupportedException ex, HttpServletRequest request,
                                    HttpServletResponse response) {
        if (isApiRequest(request)) {
            return apiErrors.handleUnexpected(ex, request);
        }
        String[] supported = ex.getSupportedMethods();
        if (supported != null && supported.length > 0) {
            response.setHeader(HttpHeaders.ALLOW, String.join(", ", supported));
        }
        return errorPage(HttpStatus.METHOD_NOT_ALLOWED, "This page cannot be used that way",
                "It does not accept " + ex.getMethod() + " requests. Start again from the home page.");
    }

    private static boolean isApiRequest(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.equals(API_ROOT) || path.startsWith(API_ROOT + "/");
    }
}
