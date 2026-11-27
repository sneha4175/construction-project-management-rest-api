package com.constructionmgmt.rules;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class BudgetAndInvoiceRulesTest {
    private static final Predicate<Long> YES = id -> true, NO = id -> false;
    private static final LocalDate D1 = LocalDate.of(2026, 2, 1), D2 = LocalDate.of(2026, 3, 1);
    private static BigDecimal bd(String v) { return new BigDecimal(v); }

    // ---- budget ----
    @Test void validBudgetLine() { assertDoesNotThrow(() -> BudgetRules.validate(101L, "CIV-100", bd("1.00"), YES)); }
    @Test void budgetNeedsExistingProject() { assertThrows(BusinessRuleException.class, () -> BudgetRules.validate(101L, "CIV-100", bd("5"), NO)); }
    @Test void budgetNeedsProjectId() { assertThrows(BusinessRuleException.class, () -> BudgetRules.validate(null, "CIV-100", bd("5"), YES)); }
    @Test void zeroAndNegativeBudgetRejected() {
        assertThrows(BusinessRuleException.class, () -> BudgetRules.validate(101L, "CIV-100", bd("0"), YES));
        assertThrows(BusinessRuleException.class, () -> BudgetRules.validate(101L, "CIV-100", bd("-10"), YES));
        assertThrows(BusinessRuleException.class, () -> BudgetRules.validate(101L, "CIV-100", null, YES));
    }
    @Test void blankCostCodeRejected() { assertThrows(BusinessRuleException.class, () -> BudgetRules.validate(101L, " ", bd("5"), YES)); }

    // ---- invoice ----
    private static void validInvoice(BigDecimal amount, LocalDate inv, LocalDate due, String status, Predicate<Long> proj, Predicate<Long> ven, Predicate<Long> bl) {
        InvoiceRules.validate(101L, 201L, 301L, "INV-1", inv, due, amount, status, proj, ven, bl);
    }
    @Test void validInvoicePasses() { assertDoesNotThrow(() -> validInvoice(bd("100"), D1, D2, "DRAFT", YES, YES, YES)); }
    @Test void dueDateEqualToInvoiceDateAllowed() { assertDoesNotThrow(() -> validInvoice(bd("100"), D1, D1, "DRAFT", YES, YES, YES)); }
    @Test void dueBeforeInvoiceDateRejected() {
        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> validInvoice(bd("100"), D2, D1, "DRAFT", YES, YES, YES));
        assertTrue(e.getMessage().contains("Due date cannot precede invoice date"));
    }
    @Test void nonPositiveAmountRejected() {
        assertThrows(BusinessRuleException.class, () -> validInvoice(bd("0"), D1, D2, "DRAFT", YES, YES, YES));
        assertThrows(BusinessRuleException.class, () -> validInvoice(bd("-1"), D1, D2, "DRAFT", YES, YES, YES));
    }
    @Test void missingReferencesRejected() {
        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> validInvoice(bd("100"), D1, D2, "DRAFT", NO, NO, NO));
        assertEquals(3, e.getViolations().size());
    }
    @Test void invalidStatusRejected() { assertThrows(BusinessRuleException.class, () -> validInvoice(bd("100"), D1, D2, "PENDING", YES, YES, YES)); }

    @Test void newInvoiceMayOnlyBeDraftOrSubmitted() {
        assertDoesNotThrow(() -> InvoiceRules.validateInitialStatus("DRAFT"));
        assertDoesNotThrow(() -> InvoiceRules.validateInitialStatus("SUBMITTED"));
        assertThrows(BusinessRuleException.class, () -> InvoiceRules.validateInitialStatus("APPROVED"));
    }
    @Test void statusTransitions() {
        assertDoesNotThrow(() -> InvoiceRules.validateTransition("DRAFT", "SUBMITTED"));
        assertDoesNotThrow(() -> InvoiceRules.validateTransition("SUBMITTED", "APPROVED"));
        assertDoesNotThrow(() -> InvoiceRules.validateTransition("SUBMITTED", "REJECTED"));
        assertDoesNotThrow(() -> InvoiceRules.validateTransition("APPROVED", "PAID"));
        assertDoesNotThrow(() -> InvoiceRules.validateTransition("SUBMITTED", "SUBMITTED")); // no-op update
        assertThrows(BusinessRuleException.class, () -> InvoiceRules.validateTransition("DRAFT", "APPROVED"));
        assertThrows(BusinessRuleException.class, () -> InvoiceRules.validateTransition("REJECTED", "APPROVED"));
        assertThrows(BusinessRuleException.class, () -> InvoiceRules.validateTransition("PAID", "DRAFT"));
    }

    // ---- approval vs remaining allocation ----
    @Test void approvalWithinRemainingAllowed() {
        assertDoesNotThrow(() -> InvoiceRules.validateApproval(bd("200000"), bd("80000"), bd("20000")));
    }
    @Test void approvalExactlyUsingRemainingAllowed() {
        assertDoesNotThrow(() -> InvoiceRules.validateApproval(bd("200000"), bd("80000"), bd("120000.00")));
    }
    @Test void approvalExceedingRemainingRejected() {
        BusinessRuleException e = assertThrows(BusinessRuleException.class,
            () -> InvoiceRules.validateApproval(bd("200000"), bd("80000"), bd("120000.01")));
        assertTrue(e.getMessage().contains("exceeds the remaining budget line allocation"));
    }
    @Test void approvalWhenAlreadyOverspentRejected() {
        assertThrows(BusinessRuleException.class, () -> InvoiceRules.validateApproval(bd("100"), bd("150"), bd("1")));
    }
}
