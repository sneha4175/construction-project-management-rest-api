package com.constructionmgmt.api.service;

import com.constructionmgmt.api.exception.InvalidRequestException;
import com.constructionmgmt.api.exception.ResourceNotFoundException;
import com.constructionmgmt.api.repository.EmployeeRepository;
import com.constructionmgmt.api.response.EmployeeResponse;
import com.constructionmgmt.api.util.RequestValidator;
import com.constructionmgmt.rules.Statuses;

import java.util.List;

public class EmployeeService {
    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    /**
     * @param rawProjectId     unparsed path value
     * @param employmentStatus optional filter (ACTIVE / ON_LEAVE / TERMINATED); blank is treated as absent
     */
    public List<EmployeeResponse> getProjectEmployees(String rawProjectId, String employmentStatus) {
        long projectId = RequestValidator.parsePositiveId(rawProjectId, "projectId");
        String status = (employmentStatus == null || employmentStatus.trim().isEmpty()) ? null : employmentStatus.trim().toUpperCase();
        if (status != null && !Statuses.EMPLOYMENT.contains(status)) {
            throw new InvalidRequestException("Invalid employment status '" + employmentStatus + "'. Allowed: ACTIVE, ON_LEAVE, TERMINATED.");
        }
        if (!repository.projectExists(projectId)) {
            throw new ResourceNotFoundException("Project " + projectId + " was not found.");
        }
        return repository.findByProjectId(projectId, status);
    }
}
