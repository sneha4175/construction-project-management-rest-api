package com.constructionmgmt.api.config;

import com.constructionmgmt.api.repository.ConnectionProvider;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * Preferred: a pooled container DataSource looked up via JNDI (default name jdbc/ConstructionDS, override with
 * env DB_JNDI_NAME). Fallback for local development only: DB_URL / DB_USER / DB_PASSWORD environment variables
 * via DriverManager (unpooled). Credentials are never hard-coded or logged.
 */
public class JndiOrEnvConnectionProvider implements ConnectionProvider {
    private static final Logger LOG = Logger.getLogger(JndiOrEnvConnectionProvider.class.getName());
    private volatile DataSource dataSource;

    @Override
    public Connection getConnection() throws SQLException {
        DataSource ds = lookupDataSource();
        if (ds != null) return ds.getConnection();

        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");
        if (url == null || user == null || password == null) {
            throw new SQLException("No JNDI DataSource found and DB_URL/DB_USER/DB_PASSWORD are not all set.");
        }
        return DriverManager.getConnection(url, user, password);
    }

    private DataSource lookupDataSource() {
        if (dataSource != null) return dataSource;
        String name = System.getenv("DB_JNDI_NAME") != null ? System.getenv("DB_JNDI_NAME") : "jdbc/ConstructionDS";
        try {
            InitialContext ctx = new InitialContext();
            dataSource = (DataSource) ctx.lookup(name);
        } catch (NamingException e) {
            LOG.fine("JNDI DataSource '" + name + "' not available; using environment configuration.");
        }
        return dataSource;
    }
}
