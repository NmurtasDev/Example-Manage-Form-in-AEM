package com.myNMsite.core.config;

import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * OSGi Configuration for Form Service integration.
 * Configures connection to external Form Service microservice with mTLS support.
 */
@ObjectClassDefinition(
    name = "Form Service Configuration",
    description = "Configuration for external Form Service microservice with mutual TLS authentication"
)
public @interface FormServiceConfiguration {

    @AttributeDefinition(
        name = "Service Base URL",
        description = "Base URL of the Form Service (e.g., https://localhost:8443)"
    )
    String serviceUrl() default "https://localhost:8443";

    @AttributeDefinition(
        name = "API Path",
        description = "API path for form endpoints (e.g., /api/form)"
    )
    String apiPath() default "/api/form";

    @AttributeDefinition(
        name = "KeyStore User",
        description = "AEM user whose KeyStore contains the client certificate for mTLS (e.g., 'form-mtls-user')"
    )
    String keystoreUser() default "form-mtls-user";

    @AttributeDefinition(
        name = "KeyStore Password",
        description = "Password for the client certificate private key in the KeyStore"
    )
    String keystorePassword() default "changeit";

    @AttributeDefinition(
        name = "TrustStore User",
        description = "AEM user whose TrustStore contains trusted CA certificates (leave empty to use global trust store)"
    )
    String truststoreUser() default "";

    @AttributeDefinition(
        name = "Connection Timeout",
        description = "Connection timeout in milliseconds"
    )
    int connectionTimeout() default 5000;

    @AttributeDefinition(
        name = "Read Timeout",
        description = "Read timeout in milliseconds"
    )
    int readTimeout() default 10000;
}
