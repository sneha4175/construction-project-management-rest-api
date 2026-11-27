package com.constructionmgmt.rules;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.function.Predicate;

/** Rules for InvoiceEO. Invoice-number uniqueness per vendor is enforced by uq_invoices_vendor_number. */
public final class InvoiceRules {
    private InvoiceRules() { }

    public static void validate(Long projectId, Long vendorId, Long budgetLineId, String invoiceNumber,
                                LocalDate invoiceDate, LocalDate dueDate, BigDecimal amount, String status,
                                Predicate<Long> projectExists, Predicate<Long> vendorExists, Predicate<Long> budgetLineExists) {
        new Violations()
            .check(projectId != null && projectExists != null && projectExists.test(projectId), "Project does not exist.")
            .check(vendorId != null && vendorExists != null && vendorExists.test(vendorId), "Vendor does not exist.")
            .check(budgetLineId != null && budgetLineExists != null && budgetLineExists.test(budgetLineId), "Budget line does not exist.")
            .requireText(invoiceNumber, "Invoice number")
            .requirePositive(amount, "Invoice amount")
            .check(invoiceDate != null, "Invoice date is required.")
            .check(dueDate != null, "Due date is required.")
            .check(invoiceDate == null || dueDate == null || !dueDate.isBefore(invoiceDate), "Due date cannot precede invoice date.")
            .requireOneOf(status, Statuses.INVOICE, "Invoice status")
            .throwIfAny();
    }

    /** New invoices may only start as DRAFT or SUBMITTED. */
    public static void validateInitialStatus(String status) {
        new Violations().check(Statuses.INVOICE_INITIAL.contains(status),
                "A new invoice must have status DRAFT or SUBMITTED.").throwIfAny();
    }

    public static void validateTransition(String from, String to) {
        Set<String> allowed = Statuses.INVOICE_TRANSITIONS.get(from);
        new Violations().check(from != null && from.equals(to) || (allowed != null && allowed.contains(to)),
                "Invoice status cannot change from " + from + " to " + to + ".").throwIfAny();
    }

    /**
     * Approval rule: approving must not push approved+paid spend above the budget line allocation.
     * @param approvedSpendExcludingThis approved+paid total of the budget line, excluding this invoice
     */
    public static void validateApproval(BigDecimal allocatedAmount, BigDecimal approvedSpendExcludingThis, BigDecimal invoiceAmount) {
        BigDecimal remaining = allocatedAmount.subtract(approvedSpendExcludingThis);
        new Violations().check(invoiceAmount.compareTo(remaining) <= 0,
                "Invoice amount " + invoiceAmount.toPlainString() + " exceeds the remaining budget line allocation of "
                + remaining.toPlainString() + ".").throwIfAny();
    }
}
