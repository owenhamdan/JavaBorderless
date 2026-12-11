package com.borderless.web.error;

import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.ModelAndView;

/**
 * Shared base for the classes that turn an exception into an HTML error page.
 * Subclasses decide which exception means what; this class builds the page the same way
 * every time, so every error a person sees has the same layout and the right HTTP status.
 */
public abstract class ErrorPageSupport {

    /** The Thymeleaf template that shows every error: templates/error.html. */
    protected static final String ERROR_VIEW = "error";

    protected final ModelAndView errorPage(HttpStatus status, String heading, String message) {
        ModelAndView page = new ModelAndView(ERROR_VIEW);
        page.setStatus(status);
        page.addObject("status", status.value());
        page.addObject("heading", heading);
        page.addObject("message", message);
        return page;
    }
}
