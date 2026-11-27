package com.constructionmgmt.rules;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ProjectRulesTest {
    private static final LocalDate D1 = LocalDate.of(2026, 1, 1), D2 = LocalDate.of(2026, 6, 1);

    @Test void validProjectPasses() {
        assertDoesNotThrow(() -> ProjectRules.validate("TOR-1", "Tower", D1, D2, "ACTIVE"));
    }
    @Test void nullDatesAreAllowed() {
        assertDoesNotThrow(() -> ProjectRules.validate("TOR-1", "Tower", null, null, "PLANNED"));
    }
    @Test void sameStartAndEndDateIsAllowed() {
        assertDoesNotThrow(() -> ProjectRules.validate("TOR-1", "Tower", D1, D1, "PLANNED"));
    }
    @Test void blankNameRejected() {
        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> ProjectRules.validate("TOR-1", "  ", D1, D2, "ACTIVE"));
        assertTrue(e.getMessage().contains("Project name is required"));
    }
    @Test void endBeforeStartRejected() {
        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> ProjectRules.validate("TOR-1", "Tower", D2, D1, "ACTIVE"));
        assertTrue(e.getMessage().contains("End date must not precede start date"));
    }
    @Test void invalidStatusRejected() {
        assertThrows(BusinessRuleException.class, () -> ProjectRules.validate("TOR-1", "Tower", D1, D2, "DONE"));
    }
    @Test void allViolationsAreReportedTogether() {
        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> ProjectRules.validate(null, null, D2, D1, null));
        assertEquals(4, e.getViolations().size());
    }
}
