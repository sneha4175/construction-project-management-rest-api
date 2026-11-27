package com.constructionmgmt.rules;

import java.math.BigDecimal;
import java.util.function.Predicate;

/** Rules for BudgetLineEO. Cost-code uniqueness per project is enforced by uq_budget_project_cost. */
public final class BudgetRules {
    private BudgetRules() { }

    public static void validate(Long projectId, String costCode, BigDecimal allocatedAmount, Predicate<Long> projectExists) {
        new Violations()
            .check(projectId != null, "Project is required.")
            .check(projectId == null || (projectExists != null && projectExists.test(projectId)),
                   "Project " + projectId + " does not exist.")
            .requireText(costCode, "Cost code")
            .requirePositive(allocatedAmount, "Allocated amount")
            .throwIfAny();
    }
}
