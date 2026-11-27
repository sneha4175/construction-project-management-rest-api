package com.constructionmgmt.api.resource;

import com.constructionmgmt.api.response.ErrorResponse;

import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Safety net: JAX-RS framework errors keep their status; anything else becomes a generic 500 (details only in the log). */
@Provider
public class GenericExceptionMapper implements ExceptionMapper<Throwable> {
    private static final Logger LOG = Logger.getLogger(GenericExceptionMapper.class.getName());

    @Override
    public Response toResponse(Throwable t) {
        if (t instanceof WebApplicationException) {
            int status = ((WebApplicationException) t).getResponse().getStatus();
            ErrorResponse body = new ErrorResponse(status, Response.Status.fromStatusCode(status) != null
                    ? Response.Status.fromStatusCode(status).getReasonPhrase() : "Error",
                    "The request could not be processed.", null);
            return Response.status(status).type(MediaType.APPLICATION_JSON).entity(body).build();
        }
        LOG.log(Level.SEVERE, "Unhandled exception", t);
        ErrorResponse body = new ErrorResponse(500, "Internal Server Error", "An unexpected error occurred.", null);
        return Response.status(500).type(MediaType.APPLICATION_JSON).entity(body).build();
    }
}
