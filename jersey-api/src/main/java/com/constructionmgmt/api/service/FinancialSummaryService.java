package com.constructionmgmt.api.service;

import com.constructionmgmt.api.repository.FinancialSummaryRepository;
import com.constructionmgmt.api.response.FinancialSummaryResponse;
import com.constructionmgmt.api.util.RequestValidator;

public class FinancialSummaryService {
    private final FinancialSummaryRepository repository;

    public FinancialSummaryService(FinancialSummaryRepository repository) {
        this.repository = repository;
    }

    /** @param rawProjectId the unparsed path value; invalid input yields a 400 */
    public FinancialSummaryResponse getSummary(String rawProjectId) {
        long projectId = RequestValidator.parsePositiveId(rawProjectId, "projectId");
        return repository.findByProjectId(projectId);
    }
}
