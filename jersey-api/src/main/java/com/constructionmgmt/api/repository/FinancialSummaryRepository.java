package com.constructionmgmt.api.repository;

import com.constructionmgmt.api.response.FinancialSummaryResponse;

public interface FinancialSummaryRepository {
    /**
     * Calls PROJECT_FINANCE_PKG.GET_PROJECT_FINANCIAL_SUMMARY.
     * @throws com.constructionmgmt.api.exception.ResourceNotFoundException when the project does not exist
     * @throws com.constructionmgmt.api.exception.DataAccessFailureException on unexpected database errors
     */
    FinancialSummaryResponse findByProjectId(long projectId);
}
