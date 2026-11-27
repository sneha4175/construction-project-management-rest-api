package com.constructionmgmt.rules;

import java.util.function.Predicate;

/** Rules for EmployeeEO. */
public final class EmployeeRules {
    private EmployeeRules() { }

    /**
     * @param projectId     assigned project, or null when unassigned
     * @param projectExists lookup supplied by the caller (ADF: a view-criteria/DB lookup)
     */
    public static void validate(String employeeNumber, String firstName, String lastName, String email,
                                String employmentStatus, Long projectId, Predicate<Long> projectExists) {
        Violations v = new Violations()
            .requireText(employeeNumber, "Employee number")
            .requireText(firstName, "First name")
            .requireText(lastName, "Last name")
            .requireEmail(email, "Email")
            .requireOneOf(employmentStatus, Statuses.EMPLOYMENT, "Employment status");
        if (projectId != null) {
            v.check(projectExists != null && projectExists.test(projectId),
                    "Assigned project " + projectId + " does not exist.");
        }
        v.throwIfAny();
    }
}
