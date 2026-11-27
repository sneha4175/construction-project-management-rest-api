package com.constructionmgmt.api.resource;

import com.constructionmgmt.api.config.ServiceRegistry;
import com.constructionmgmt.api.response.FinancialSummaryResponse;
import com.constructionmgmt.api.service.FinancialSummaryService;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

/** GET /api/v1/projects/{projectId}/financial-summary */
@Path("/projects/{projectId}/financial-summary")
@Produces(MediaType.APPLICATION_JSON)
public class FinancialSummaryResource {
    private final FinancialSummaryService service;

    public FinancialSummaryResource() { this(ServiceRegistry.financialSummaryService()); }

    // package-private on purpose: used by tests; Jersey only considers public constructors
    FinancialSummaryResource(FinancialSummaryService service) { this.service = service; }

    @GET
    public Response getFinancialSummary(@PathParam("projectId") String projectId) {
        FinancialSummaryResponse body = service.getSummary(projectId);
        return Response.ok(body).build();
    }
}
