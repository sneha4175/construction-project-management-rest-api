package com.constructionmgmt.rules;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Valid status values (mirrors the CHECK constraints in database/02_constraints_indexes.sql). */
public final class Statuses {
    private Statuses() { }

    public static final Set<String> PROJECT = set("PLANNED", "ACTIVE", "ON_HOLD", "COMPLETED", "CANCELLED");
    public static final Set<String> EMPLOYMENT = set("ACTIVE", "ON_LEAVE", "TERMINATED");
    public static final Set<String> VENDOR = set("ACTIVE", "INACTIVE", "BLOCKED");
    public static final Set<String> INVOICE = set("DRAFT", "SUBMITTED", "APPROVED", "REJECTED", "PAID");
    /** Statuses that count as approved expenditure against a budget line. */
    public static final Set<String> INVOICE_COUNTS_AS_SPEND = set("APPROVED", "PAID");
    /** Statuses a new invoice may be created in. */
    public static final Set<String> INVOICE_INITIAL = set("DRAFT", "SUBMITTED");

    /** Allowed invoice status transitions (business layer only; the DB just checks the value list). */
    public static final Map<String, Set<String>> INVOICE_TRANSITIONS;
    static {
        Map<String, Set<String>> m = new LinkedHashMap<String, Set<String>>();
        m.put("DRAFT", set("SUBMITTED"));
        m.put("SUBMITTED", set("APPROVED", "REJECTED"));
        m.put("APPROVED", set("PAID"));
        m.put("REJECTED", set("DRAFT"));
        m.put("PAID", set());
        INVOICE_TRANSITIONS = Collections.unmodifiableMap(m);
    }

    private static Set<String> set(String... v) {
        return Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(v)));
    }
}
