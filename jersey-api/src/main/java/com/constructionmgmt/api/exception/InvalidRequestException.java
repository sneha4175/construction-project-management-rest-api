package com.constructionmgmt.api.exception;

import java.util.List;

/** HTTP 400. */
public class InvalidRequestException extends ApiException {
    private static final long serialVersionUID = 1L;
    public InvalidRequestException(String message) { super(400, "Bad Request", message, null, null); }
    public InvalidRequestException(String message, List<String> details) { super(400, "Bad Request", message, details, null); }
}
