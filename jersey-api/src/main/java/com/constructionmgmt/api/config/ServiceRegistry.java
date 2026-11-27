package com.constructionmgmt.api.config;

import com.constructionmgmt.api.repository.OracleEmployeeRepository;
import com.constructionmgmt.api.repository.OracleFinancialSummaryRepository;
import com.constructionmgmt.api.service.EmployeeService;
import com.constructionmgmt.api.service.FinancialSummaryService;

/** Minimal manual wiring (no DI framework needed for two services). */
public final class ServiceRegistry {
    private static final JndiOrEnvConnectionProvider CONNECTIONS = new JndiOrEnvConnectionProvider();
    private static final FinancialSummaryService FINANCIAL = new FinancialSummaryService(new OracleFinancialSummaryRepository(CONNECTIONS));
    private static final EmployeeService EMPLOYEES = new EmployeeService(new OracleEmployeeRepository(CONNECTIONS));

    private ServiceRegistry() { }

    public static FinancialSummaryService financialSummaryService() { return FINANCIAL; }
    public static EmployeeService employeeService() { return EMPLOYEES; }
}
