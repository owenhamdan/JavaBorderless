package com.borderless.dto;

import java.time.Instant;
import java.util.List;

/**
 * The JSON body of every error the API returns, so clients always get the same shape.
 * details lists each invalid field, for example "fullName: must not be blank".
 */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details) {
}
