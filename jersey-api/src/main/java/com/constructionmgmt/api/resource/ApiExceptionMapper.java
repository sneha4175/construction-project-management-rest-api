package com.constructionmgmt.api.resource;

import com.constructionmgmt.api.exception.ApiException;
import com.constructionmgmt.api.response.ErrorResponse;

import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/** Maps expected failures (400/404/409/500 with safe messages) to the standard JSON error body. */
@Provider
public class ApiExceptionMapper implements ExceptionMapper<ApiException> {
    @Override
    public Response toResponse(ApiException e) {
        ErrorResponse body = new ErrorResponse(e.getHttpStatus(), e.getErrorName(), e.getMessage(), e.getDetails());
        return Response.status(e.getHttpStatus()).type(MediaType.APPLICATION_JSON).entity(body).build();
    }
}
