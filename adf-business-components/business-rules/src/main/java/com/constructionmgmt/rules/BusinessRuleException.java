package com.constructionmgmt.rules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Thrown when one or more business rules are violated. Carries every violation message. */
public class BusinessRuleException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final List<String> violations;

    public BusinessRuleException(List<String> violations) {
        super(String.join("; ", violations));
        this.violations = Collections.unmodifiableList(new ArrayList<String>(violations));
    }

    public List<String> getViolations() { return violations; }
}
