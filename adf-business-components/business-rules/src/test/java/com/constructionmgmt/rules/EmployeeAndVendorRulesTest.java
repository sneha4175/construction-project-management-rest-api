package com.constructionmgmt.rules;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EmployeeAndVendorRulesTest {
    @Test void validEmployeeUnassigned() {
        assertDoesNotThrow(() -> EmployeeRules.validate("E1", "Ann", "Lee", "ann@x.com", "ACTIVE", null, id -> false));
    }
    @Test void validEmployeeAssignedToExistingProject() {
        assertDoesNotThrow(() -> EmployeeRules.validate("E1", "Ann", "Lee", "ann@x.com", "ACTIVE", 101L, id -> id == 101L));
    }
    @Test void assignmentToMissingProjectRejected() {
        BusinessRuleException e = assertThrows(BusinessRuleException.class,
            () -> EmployeeRules.validate("E1", "Ann", "Lee", "ann@x.com", "ACTIVE", 999L, id -> false));
        assertTrue(e.getMessage().contains("does not exist"));
    }
    @Test void badEmailsRejected() {
        for (String bad : new String[] {"", "plain", "a@b", "a b@c.com", "@c.com", "a@@c.com"}) {
            assertThrows(BusinessRuleException.class,
                () -> EmployeeRules.validate("E1", "Ann", "Lee", bad, "ACTIVE", null, id -> true), "should reject: '" + bad + "'");
        }
    }
    @Test void missingNamesAndNumberRejected() {
        BusinessRuleException e = assertThrows(BusinessRuleException.class,
            () -> EmployeeRules.validate(" ", "", null, "ann@x.com", "ACTIVE", null, id -> true));
        assertEquals(3, e.getViolations().size());
    }
    @Test void invalidEmploymentStatusRejected() {
        assertThrows(BusinessRuleException.class, () -> EmployeeRules.validate("E1", "Ann", "Lee", "ann@x.com", "FIRED", null, id -> true));
    }
    @Test void validVendor() {
        assertDoesNotThrow(() -> VendorRules.validate("V1", "Acme", "ar@acme.com", "ACTIVE"));
    }
    @Test void vendorWithoutNameOrWithBadEmailRejected() {
        BusinessRuleException e = assertThrows(BusinessRuleException.class, () -> VendorRules.validate("V1", "", "nope", "ACTIVE"));
        assertEquals(2, e.getViolations().size());
    }
    @Test void invalidVendorStatusRejected() {
        assertThrows(BusinessRuleException.class, () -> VendorRules.validate("V1", "Acme", "ar@acme.com", "GONE"));
    }
}
