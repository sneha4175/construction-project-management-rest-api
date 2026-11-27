package com.constructionmgmt.api.util;

import com.constructionmgmt.api.exception.InvalidRequestException;

/** Request-parameter validation (kept free of JAX-RS so it is unit-testable). */
public final class RequestValidator {
    private RequestValidator() { }

    /** Parses a path/query id. Returns 400 (not JAX-RS's default 404) for non-numeric or non-positive values. */
    public static long parsePositiveId(String raw, String name) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new InvalidRequestException(name + " is required.");
        }
        long value;
        try {
            value = Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            throw new InvalidRequestException(name + " must be a positive whole number.");
        }
        if (value <= 0) throw new InvalidRequestException(name + " must be a positive number.");
        return value;
    }
}
