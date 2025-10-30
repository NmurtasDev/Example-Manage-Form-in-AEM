package com.myNMsite.core.config;

import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * OSGi Configuration for PostgreSQL database connection.
 */
@ObjectClassDefinition(
    name = "Database Configuration",
    description = "Configuration for PostgreSQL database connection for form submissions"
)
public @interface DatabaseConfiguration {

    @AttributeDefinition(
        name = "Database URL",
        description = "JDBC URL for PostgreSQL database (e.g., jdbc:postgresql://localhost:5432/formdb)"
    )
    String jdbcUrl() default "jdbc:postgresql://localhost:5432/formdb";

    @AttributeDefinition(
        name = "Database User",
        description = "Database username"
    )
    String dbUser() default "formuser";

    @AttributeDefinition(
        name = "Database Password",
        description = "Database password"
    )
    String dbPassword() default "formpassword";

    @AttributeDefinition(
        name = "Connection Pool Size",
        description = "Maximum number of connections in the pool"
    )
    int poolSize() default 10;

    @AttributeDefinition(
        name = "Connection Timeout",
        description = "Connection timeout in milliseconds"
    )
    int connectionTimeout() default 30000;
}
