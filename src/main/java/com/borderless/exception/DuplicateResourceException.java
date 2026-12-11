package com.borderless.exception;

import java.sql.SQLException;

/**
 * A candidate with the same full name, or a job with the same title, already exists.
 * Names and titles are used to look records up, so they must be unique. Handled as HTTP 409.
 */
public class DuplicateResourceException extends BorderlessException {

    public DuplicateResourceException(String resource, String field, String value) {
        super(resource + " with " + field + " '" + value + "' already exists");
    }

    /** H2 reports a unique-key violation with this SQL state. */
    public static boolean isUniqueViolation(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
