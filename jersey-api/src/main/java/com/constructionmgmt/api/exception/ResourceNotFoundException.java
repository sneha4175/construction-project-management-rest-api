package com.constructionmgmt.api.exception;

/** HTTP 404. */
public class ResourceNotFoundException extends ApiException {
    private static final long serialVersionUID = 1L;
    public ResourceNotFoundException(String message) { super(404, "Not Found", message, null, null); }
}
