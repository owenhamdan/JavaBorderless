package com.borderless.exception;

/** No candidate has the requested id. Handled as HTTP 404. */
public class CandidateNotFoundException extends ResourceNotFoundException {

    public CandidateNotFoundException(Long id) {
        super("Candidate", id);
    }
}
