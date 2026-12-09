package com.borderless.exception;

/**
 * A candidate with the same full name, or a job with the same title, already exists.
 * Names and titles are used to look records up, so they must be unique. Handled as HTTP 409.
 */
public class DuplicateResourceException extends BorderlessException {

    public DuplicateResourceException(String resource, String field, String value) {
        super(resource + " with " + field + " '" + value + "' already exists");
    }
}
