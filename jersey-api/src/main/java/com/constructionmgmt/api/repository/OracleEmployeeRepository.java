package com.constructionmgmt.api.repository;

import com.constructionmgmt.api.exception.DataAccessFailureException;
import com.constructionmgmt.api.response.EmployeeResponse;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** JDBC queries only; always parameterised (no string concatenation of input). */
public class OracleEmployeeRepository implements EmployeeRepository {
    private static final Logger LOG = Logger.getLogger(OracleEmployeeRepository.class.getName());
    private static final String EXISTS_SQL = "SELECT 1 FROM projects WHERE project_id = ?";
    private static final String LIST_SQL =
        "SELECT employee_id, employee_number, first_name, last_name, job_title, employment_status "
      + "FROM employees WHERE project_id = ? AND (? IS NULL OR employment_status = ?) "
      + "ORDER BY last_name, first_name";

    private final ConnectionProvider connections;

    public OracleEmployeeRepository(ConnectionProvider connections) {
        this.connections = connections;
    }

    @Override
    public boolean projectExists(long projectId) {
        try (Connection con = connections.getConnection(); PreparedStatement ps = con.prepareStatement(EXISTS_SQL)) {
            ps.setLong(1, projectId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Project existence check failed for " + projectId, e);
            throw new DataAccessFailureException("Unable to retrieve project employees.", e);
        }
    }

    @Override
    public List<EmployeeResponse> findByProjectId(long projectId, String employmentStatus) {
        try (Connection con = connections.getConnection(); PreparedStatement ps = con.prepareStatement(LIST_SQL)) {
            ps.setLong(1, projectId);
            ps.setString(2, employmentStatus);
            ps.setString(3, employmentStatus);
            List<EmployeeResponse> result = new ArrayList<EmployeeResponse>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new EmployeeResponse(rs.getLong("employee_id"), rs.getString("employee_number"),
                        rs.getString("first_name"), rs.getString("last_name"),
                        rs.getString("job_title"), rs.getString("employment_status")));
                }
            }
            return result;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Employee query failed for project " + projectId, e);
            throw new DataAccessFailureException("Unable to retrieve project employees.", e);
        }
    }
}
