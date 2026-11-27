package com.constructionmgmt.api.repository;

import com.constructionmgmt.api.response.EmployeeResponse;

import java.util.List;

public interface EmployeeRepository {
    boolean projectExists(long projectId);

    /** @param employmentStatus optional filter; null returns all statuses */
    List<EmployeeResponse> findByProjectId(long projectId, String employmentStatus);
}
