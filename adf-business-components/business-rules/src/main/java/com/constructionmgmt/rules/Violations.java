package com.constructionmgmt.rules;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Small collector + shared checks used by the per-entity rule classes. */
final class Violations {
    /** Same shape as the CHECK constraint regex in the database. */
    static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final List<String> messages = new ArrayList<String>();

    Violations requireText(String value, String label) {
        if (value == null || value.trim().isEmpty()) messages.add(label + " is required.");
        return this;
    }

    Violations requireEmail(String value, String label) {
        if (value == null || value.trim().isEmpty()) messages.add(label + " is required.");
        else if (!EMAIL.matcher(value.trim()).matches()) messages.add(label + " is not a valid email address.");
        return this;
    }

    Violations requireOneOf(String value, java.util.Set<String> allowed, String label) {
        if (value == null || !allowed.contains(value)) messages.add(label + " must be one of " + new java.util.TreeSet<String>(allowed) + ".");
        return this;
    }

    Violations requirePositive(BigDecimal value, String label) {
        if (value == null) messages.add(label + " is required.");
        else if (value.signum() <= 0) messages.add(label + " must be greater than zero.");
        return this;
    }

    Violations check(boolean ok, String message) {
        if (!ok) messages.add(message);
        return this;
    }

    List<String> list() { return messages; }

    /** Throws if anything was collected. */
    void throwIfAny() {
        if (!messages.isEmpty()) throw new BusinessRuleException(messages);
    }
}
