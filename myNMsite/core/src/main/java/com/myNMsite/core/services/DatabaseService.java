package com.myNMsite.core.services;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Service for managing database connections.
 */
public interface DatabaseService {

    /**
     * Get a database connection from the pool.
     *
     * @return Database connection
     * @throws SQLException if connection cannot be established
     */
    Connection getConnection() throws SQLException;

    /**
     * Check if database is available.
     *
     * @return true if database is reachable
     */
    boolean isDatabaseAvailable();

    /**
     * Initialize database schema if needed.
     */
    void initializeSchema();
}
