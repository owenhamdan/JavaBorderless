package com.borderless.exception;

/** No job posting has the requested id. Handled as HTTP 404. */
public class JobNotFoundException extends ResourceNotFoundException {

    public JobNotFoundException(Long id) {
        super("Job", id);
    }
}
