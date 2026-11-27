package com.constructionmgmt.api.repository;

import com.constructionmgmt.api.exception.DataAccessFailureException;
import com.constructionmgmt.api.exception.InvalidRequestException;
import com.constructionmgmt.api.exception.ResourceNotFoundException;
import com.constructionmgmt.api.response.FinancialSummaryResponse;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.logging.Level;
import java.util.logging.Logger;

/** JDBC implementation. All financial arithmetic lives in the PL/SQL package; nothing is recalculated here. */
public class OracleFinancialSummaryRepository implements FinancialSummaryRepository {
    private static final Logger LOG = Logger.getLogger(OracleFinancialSummaryRepository.class.getName());
    private static final String CALL = "{ call project_finance_pkg.get_project_financial_summary(?,?,?,?,?,?,?) }";

    private final ConnectionProvider connections;

    public OracleFinancialSummaryRepository(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public FinancialSummaryResponse findByProjectId(long projectId) {
        try (Connection con = connections.getConnection(); CallableStatement cs = con.prepareCall(CALL)) {
            cs.setLong(1, projectId);
            cs.registerOutParameter(2, Types.VARCHAR);  // project code
            cs.registerOutParameter(3, Types.VARCHAR);  // project name
            cs.registerOutParameter(4, Types.NUMERIC);  // total budget
            cs.registerOutParameter(5, Types.NUMERIC);  // approved invoice total
            cs.registerOutParameter(6, Types.NUMERIC);  // remaining budget
            cs.registerOutParameter(7, Types.NUMERIC);  // invoice count
            cs.execute();
            return new FinancialSummaryResponse(projectId, cs.getString(2), cs.getString(3),
                    cs.getBigDecimal(4), cs.getBigDecimal(5), cs.getBigDecimal(6), cs.getInt(7));
        } catch (SQLException e) {
            // RAISE_APPLICATION_ERROR(-20001 / -20002) arrives as SQLException.getErrorCode() 20001 / 20002
            if (e.getErrorCode() == 20001) throw new ResourceNotFoundException("Project " + projectId + " was not found.");
            if (e.getErrorCode() == 20002) throw new InvalidRequestException("Project id must be a positive number.");
            LOG.log(Level.SEVERE, "Financial summary query failed for project " + projectId, e);
            throw new DataAccessFailureException("Unable to retrieve the financial summary.", e);
        }
    }
}
