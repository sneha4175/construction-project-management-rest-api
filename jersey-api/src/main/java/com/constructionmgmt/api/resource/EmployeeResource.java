package com.constructionmgmt.api.resource;

import com.constructionmgmt.api.config.ServiceRegistry;
import com.constructionmgmt.api.response.EmployeeResponse;
import com.constructionmgmt.api.service.EmployeeService;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.GenericEntity;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.List;

/** GET /api/v1/projects/{projectId}/employees[?status=ACTIVE] */
@Path("/projects/{projectId}/employees")
@Produces(MediaType.APPLICATION_JSON)
public class EmployeeResource {
    private final EmployeeService service;

    public EmployeeResource() { this(ServiceRegistry.employeeService()); }

    EmployeeResource(EmployeeService service) { this.service = service; }

    @GET
    public Response getProjectEmployees(@PathParam("projectId") String projectId,
                                        @QueryParam("status") String status) {
        List<EmployeeResponse> employees = service.getProjectEmployees(projectId, status);
        return Response.ok(new GenericEntity<List<EmployeeResponse>>(employees) { }).build();
    }
}
