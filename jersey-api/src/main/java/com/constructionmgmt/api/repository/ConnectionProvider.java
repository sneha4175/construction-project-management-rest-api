package com.constructionmgmt.api.repository;

import java.sql.Connection;
import java.sql.SQLException;

/** Abstraction over where connections come from (JNDI pool in WebLogic, env vars locally, fakes in tests). */
@FunctionalInterface
public interface ConnectionProvider {
    Connection getConnection() throws SQLException;
}
