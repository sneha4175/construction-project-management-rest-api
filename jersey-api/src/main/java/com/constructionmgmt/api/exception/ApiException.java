package com.constructionmgmt.api.exception;

import java.util.Collections;
import java.util.List;

/** Base type of all expected API failures. Carries the HTTP status so no JAX-RS type leaks into the service layer. */
public abstract class ApiException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final int httpStatus;
    private final String errorName;
    private final List<String> details;

    protected ApiException(int httpStatus, String errorName, String message, List<String> details, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
        this.errorName = errorName;
        this.details = details == null ? Collections.<String>emptyList() : details;
    }

    public int getHttpStatus() { return httpStatus; }
    public String getErrorName() { return errorName; }
    public List<String> getDetails() { return details; }
}
