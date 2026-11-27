package com.constructionmgmt.api.response;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

/** Consistent JSON error body. Never contains stack traces, SQL or credentials. */
public class ErrorResponse {
    private final int status;
    private final String error;
    private final String message;
    private final List<String> details;
    private final String timestamp = Instant.now().toString();

    public ErrorResponse(int status, String error, String message, List<String> details) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.details = details == null ? Collections.<String>emptyList() : details;
    }

    public int getStatus() { return status; }
    public String getError() { return error; }
    public String getMessage() { return message; }
    public List<String> getDetails() { return details; }
    public String getTimestamp() { return timestamp; }
}
