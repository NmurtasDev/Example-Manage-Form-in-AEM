package com.myNMsite.core.services.impl;

import com.myNMsite.core.config.DatabaseConfiguration;
import com.myNMsite.core.services.DatabaseService;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.metatype.annotations.Designate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Implementation of DatabaseService using HikariCP connection pool.
 */
@Component(service = DatabaseService.class, immediate = true)
@Designate(ocd = DatabaseConfiguration.class)
public class DatabaseServiceImpl implements DatabaseService {

    private static final Logger LOG = LoggerFactory.getLogger(DatabaseServiceImpl.class);

    private HikariDataSource dataSource;

    @Activate
    @Modified
    protected void activate(DatabaseConfiguration config) {
        LOG.info("Activating DatabaseService with URL: {}", config.jdbcUrl());

        // Close existing datasource if present
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }

        // Configure HikariCP
        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setJdbcUrl(config.jdbcUrl());
        hikariConfig.setUsername(config.dbUser());
        hikariConfig.setPassword(config.dbPassword());
        hikariConfig.setMaximumPoolSize(config.poolSize());
        hikariConfig.setConnectionTimeout(config.connectionTimeout());
        hikariConfig.setDriverClassName("org.postgresql.Driver");

        // Pool settings
        hikariConfig.setPoolName("AEM-FormSubmission-Pool");
        hikariConfig.setMinimumIdle(2);
        hikariConfig.setIdleTimeout(600000); // 10 minutes
        hikariConfig.setMaxLifetime(1800000); // 30 minutes

        try {
            dataSource = new HikariDataSource(hikariConfig);
            LOG.info("Database connection pool initialized successfully");

            // Initialize schema
            initializeSchema();

        } catch (Exception e) {
            LOG.error("Failed to initialize database connection pool", e);
        }
    }

    @Deactivate
    protected void deactivate() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            LOG.info("Database connection pool closed");
        }
    }

    @Override
    public Connection getConnection() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            throw new SQLException("DataSource is not available");
        }
        return dataSource.getConnection();
    }

    @Override
    public boolean isDatabaseAvailable() {
        try (Connection conn = getConnection()) {
            return conn.isValid(2);
        } catch (SQLException e) {
            LOG.debug("Database not available: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void initializeSchema() {
        LOG.info("Initializing database schema...");

        String createTableSQL = "CREATE TABLE IF NOT EXISTS form_submissions (" +
            "id SERIAL PRIMARY KEY," +
            "form_name VARCHAR(255) NOT NULL," +
            "submission_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "form_data JSONB NOT NULL," +
            "user_agent TEXT," +
            "ip_address VARCHAR(45)," +
            "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
            ")";

        String createIndexSQL = "CREATE INDEX IF NOT EXISTS idx_form_submissions_form_name " +
            "ON form_submissions(form_name)";

        String createIndexDateSQL = "CREATE INDEX IF NOT EXISTS idx_form_submissions_date " +
            "ON form_submissions(submission_date)";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute(createTableSQL);
            LOG.info("Table 'form_submissions' created or already exists");

            stmt.execute(createIndexSQL);
            stmt.execute(createIndexDateSQL);
            LOG.info("Indexes created successfully");

        } catch (SQLException e) {
            LOG.error("Failed to initialize database schema", e);
        }
    }
}
