package com.borderless.exception;

/**
 * Base class for every business-rule error in Borderless.
 * Services throw a subclass; GlobalExceptionHandler turns it into an HTTP response.
 */
public abstract class BorderlessException extends RuntimeException {

    protected BorderlessException(String message) {
        super(message);
    }
}
