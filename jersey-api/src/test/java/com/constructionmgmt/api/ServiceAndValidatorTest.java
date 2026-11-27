package com.constructionmgmt.api;

import static org.junit.jupiter.api.Assertions.*;

import com.constructionmgmt.api.exception.*;
import com.constructionmgmt.api.repository.EmployeeRepository;
import com.constructionmgmt.api.repository.FinancialSummaryRepository;
import com.constructionmgmt.api.response.EmployeeResponse;
import com.constructionmgmt.api.response.ErrorResponse;
import com.constructionmgmt.api.response.FinancialSummaryResponse;
import com.constructionmgmt.api.service.EmployeeService;
import com.constructionmgmt.api.service.FinancialSummaryService;
import com.constructionmgmt.api.util.RequestValidator;

import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;

class ServiceAndValidatorTest {

    // ---------- fakes ----------
    static class FakeFinance implements FinancialSummaryRepository {
        long lastId = -1;
        public FinancialSummaryResponse findByProjectId(long id) {
            lastId = id;
            if (id == 404) throw new ResourceNotFoundException("Project 404 was not found.");
            return new FinancialSummaryResponse(id, "TOR-2026-001", "Commercial Building Project",
                    new BigDecimal("500000"), new BigDecimal("185000"), new BigDecimal("315000"), 12);
        }
    }
    static class FakeEmployees implements EmployeeRepository {
        String lastStatus = "unset";
        public boolean projectExists(long id) { return id == 101; }
        public List<EmployeeResponse> findByProjectId(long id, String status) {
            lastStatus = status;
            return Arrays.asList(new EmployeeResponse(1, "EMP-1", "Priya", "Sharma", "Project Manager", "ACTIVE"));
        }
    }

    // ---------- RequestValidator ----------
    @Test void parsesValidId() { assertEquals(101L, RequestValidator.parsePositiveId(" 101 ", "projectId")); }
    @Test void rejectsBadIdsWith400() {
        for (String bad : new String[] {null, "", "  ", "abc", "1.5", "0", "-7", "99999999999999999999"}) {
            InvalidRequestException e = assertThrows(InvalidRequestException.class, () -> RequestValidator.parsePositiveId(bad, "projectId"), "input: " + bad);
            assertEquals(400, e.getHttpStatus());
        }
    }

    // ---------- FinancialSummaryService ----------
    @Test void summaryDelegatesWithParsedId() {
        FakeFinance repo = new FakeFinance();
        FinancialSummaryResponse r = new FinancialSummaryService(repo).getSummary("101");
        assertEquals(101L, repo.lastId);
        assertEquals("TOR-2026-001", r.getProjectCode());
        assertEquals(new BigDecimal("315000.00"), r.getRemainingBudget());
        assertEquals(12, r.getInvoiceCount());
    }
    @Test void summaryInvalidIdNeverReachesRepository() {
        FakeFinance repo = new FakeFinance();
        assertThrows(InvalidRequestException.class, () -> new FinancialSummaryService(repo).getSummary("abc"));
        assertEquals(-1, repo.lastId);
    }
    @Test void summaryNotFoundPropagates404() {
        ResourceNotFoundException e = assertThrows(ResourceNotFoundException.class, () -> new FinancialSummaryService(new FakeFinance()).getSummary("404"));
        assertEquals(404, e.getHttpStatus());
    }
    @Test void summaryMoneyIsNormalisedToTwoDecimalsAndNullsBecomeZero() {
        FinancialSummaryResponse r = new FinancialSummaryResponse(5, "C", "N", null, null, null, 0);
        assertEquals(new BigDecimal("0.00"), r.getTotalBudget());
        assertEquals("0.00", r.getApprovedInvoiceTotal().toPlainString());
        assertEquals("1.50", new FinancialSummaryResponse(5, "C", "N", new BigDecimal("1.5"), BigDecimal.ZERO, BigDecimal.ZERO, 0).getTotalBudget().toPlainString());
    }

    // ---------- EmployeeService ----------
    @Test void employeesReturnedForExistingProject() {
        List<EmployeeResponse> list = new EmployeeService(new FakeEmployees()).getProjectEmployees("101", null);
        assertEquals(1, list.size());
        assertEquals("Sharma", list.get(0).getLastName());
    }
    @Test void employeesUnknownProjectIs404() {
        assertThrows(ResourceNotFoundException.class, () -> new EmployeeService(new FakeEmployees()).getProjectEmployees("5", null));
    }
    @Test void employeesInvalidIdIs400() {
        assertThrows(InvalidRequestException.class, () -> new EmployeeService(new FakeEmployees()).getProjectEmployees("x", null));
    }
    @Test void employeesInvalidStatusFilterIs400() {
        assertThrows(InvalidRequestException.class, () -> new EmployeeService(new FakeEmployees()).getProjectEmployees("101", "FIRED"));
    }
    @Test void employeesStatusFilterIsNormalisedAndBlankMeansNoFilter() {
        FakeEmployees repo = new FakeEmployees();
        new EmployeeService(repo).getProjectEmployees("101", " active ");
        assertEquals("ACTIVE", repo.lastStatus);
        new EmployeeService(repo).getProjectEmployees("101", "  ");
        assertNull(repo.lastStatus);
    }

    // ---------- exception / error-body design ----------
    @Test void apiExceptionsCarryCorrectHttpStatus() {
        assertEquals(400, new InvalidRequestException("x").getHttpStatus());
        assertEquals(404, new ResourceNotFoundException("x").getHttpStatus());
        assertEquals(409, new BusinessConflictException("x").getHttpStatus());
        assertEquals(500, new DataAccessFailureException("x", new RuntimeException("secret jdbc:oracle://user/pass")).getHttpStatus());
    }
    @Test void serverErrorMessageDoesNotLeakCause() {
        DataAccessFailureException e = new DataAccessFailureException("Unable to retrieve the financial summary.", new RuntimeException("ORA-01017 password=hunter2"));
        assertFalse(e.getMessage().contains("hunter2"));
        ErrorResponse body = new ErrorResponse(e.getHttpStatus(), e.getErrorName(), e.getMessage(), e.getDetails());
        assertEquals(500, body.getStatus());
        assertFalse(body.getMessage().contains("ORA-"));
        assertNotNull(body.getTimestamp());
        assertTrue(body.getDetails().isEmpty());
    }
}
