package com.constructionmgmt.rules;

import java.time.LocalDate;

/** Rules for ProjectEO. Uniqueness of project_code is enforced by the DB unique key (surfaced as 409). */
public final class ProjectRules {
    private ProjectRules() { }

    public static void validate(String projectCode, String projectName, LocalDate startDate, LocalDate endDate, String status) {
        new Violations()
            .requireText(projectCode, "Project code")
            .requireText(projectName, "Project name")
            .requireOneOf(status, Statuses.PROJECT, "Project status")
            .check(startDate == null || endDate == null || !endDate.isBefore(startDate),
                   "End date must not precede start date.")
            .throwIfAny();
    }
}
