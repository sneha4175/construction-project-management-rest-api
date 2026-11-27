package com.constructionmgmt.api.exception;

/** HTTP 409 - duplicate record or business-rule conflict. */
public class BusinessConflictException extends ApiException {
    private static final long serialVersionUID = 1L;
    public BusinessConflictException(String message) { super(409, "Conflict", message, null, null); }
}
