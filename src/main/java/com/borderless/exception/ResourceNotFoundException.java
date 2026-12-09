package com.borderless.exception;

/** Base class for "this id does not exist" errors. Handled as HTTP 404. */
public abstract class ResourceNotFoundException extends BorderlessException {

    protected ResourceNotFoundException(String resource, Long id) {
        super(resource + " with id " + id + " was not found");
    }
}
