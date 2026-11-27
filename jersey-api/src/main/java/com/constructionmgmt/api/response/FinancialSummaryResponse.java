package com.constructionmgmt.api.response;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** JSON body of GET /projects/{projectId}/financial-summary. */
public class FinancialSummaryResponse {
    private final long projectId;
    private final String projectCode;
    private final String projectName;
    private final BigDecimal totalBudget;
    private final BigDecimal approvedInvoiceTotal;
    private final BigDecimal remainingBudget;
    private final int invoiceCount;

    public FinancialSummaryResponse(long projectId, String projectCode, String projectName, BigDecimal totalBudget,
                                    BigDecimal approvedInvoiceTotal, BigDecimal remainingBudget, int invoiceCount) {
        this.projectId = projectId;
        this.projectCode = projectCode;
        this.projectName = projectName;
        // Fixed scale keeps JSON like 500000.00 (never scientific notation).
        this.totalBudget = money(totalBudget);
        this.approvedInvoiceTotal = money(approvedInvoiceTotal);
        this.remainingBudget = money(remainingBudget);
        this.invoiceCount = invoiceCount;
    }

    private static BigDecimal money(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP);
    }

    public long getProjectId() { return projectId; }
    public String getProjectCode() { return projectCode; }
    public String getProjectName() { return projectName; }
    public BigDecimal getTotalBudget() { return totalBudget; }
    public BigDecimal getApprovedInvoiceTotal() { return approvedInvoiceTotal; }
    public BigDecimal getRemainingBudget() { return remainingBudget; }
    public int getInvoiceCount() { return invoiceCount; }
}
