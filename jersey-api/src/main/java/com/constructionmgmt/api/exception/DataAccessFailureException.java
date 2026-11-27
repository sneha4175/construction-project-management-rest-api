package com.constructionmgmt.api.exception;

/** HTTP 500. The message is deliberately generic; the cause is logged, never returned. */
public class DataAccessFailureException extends ApiException {
    private static final long serialVersionUID = 1L;
    public DataAccessFailureException(String message, Throwable cause) { super(500, "Internal Server Error", message, null, cause); }
}
