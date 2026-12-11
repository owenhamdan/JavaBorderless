package com.borderless.web.form;

/**
 * An HTML form that can be turned into one of the API's request DTOs.
 *
 * <p>The page controllers send the same request objects to the services as the REST
 * controllers do, so a form in the browser and a JSON call obey the same rules.
 * {@link FormValidator} works with any implementation of this interface.
 *
 * @param <R> the request DTO this form produces
 */
public interface RequestForm<R> {

    /** Builds the request DTO from what the user typed. Nothing is validated here. */
    R toRequest();
}
