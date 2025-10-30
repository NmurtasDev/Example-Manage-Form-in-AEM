package com.myNMsite.core.services.impl;

import com.adobe.granite.keystore.KeyStoreService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.myNMsite.core.config.FormServiceConfiguration;
import com.myNMsite.core.models.FormSchema;
import com.myNMsite.core.services.FormSchemaService;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.ssl.SSLContextBuilder;
import org.apache.http.util.EntityUtils;
import org.apache.sling.api.resource.LoginException;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.Designate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.net.ssl.SSLContext;
import java.io.IOException;
import java.security.KeyStore;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Implementation of FormSchemaService.
 * Fetches form schemas from external microservice using mutual TLS (mTLS).
 * Uses AEM KeyStoreService for proper certificate management.
 */
@Component(service = FormSchemaService.class, immediate = true)
@Designate(ocd = FormServiceConfiguration.class)
public class FormSchemaServiceImpl implements FormSchemaService {

    private static final Logger LOG = LoggerFactory.getLogger(FormSchemaServiceImpl.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String SERVICE_USER = "formServiceUser";

    @Reference
    private KeyStoreService keyStoreService;

    @Reference
    private ResourceResolverFactory resourceResolverFactory;

    private String serviceUrl;
    private String apiPath;
    private String keystoreUser;
    private String keystorePassword;
    private String truststoreUser;
    private int connectionTimeout;
    private int readTimeout;

    @Activate
    @Modified
    protected void activate(FormServiceConfiguration config) {
        this.serviceUrl = config.serviceUrl();
        this.apiPath = config.apiPath();
        this.keystoreUser = config.keystoreUser();
        this.keystorePassword = config.keystorePassword();
        this.truststoreUser = config.truststoreUser();
        this.connectionTimeout = config.connectionTimeout();
        this.readTimeout = config.readTimeout();

        LOG.info("FormSchemaService activated with URL: {}", serviceUrl);
    }

    @Override
    public Optional<FormSchema> getFormSchema(String formName) {
        if (formName == null || formName.trim().isEmpty()) {
            LOG.warn("Form name is null or empty");
            return Optional.empty();
        }

        String endpoint = serviceUrl + apiPath + "/" + formName;
        LOG.debug("Fetching form schema from: {}", endpoint);

        Map<String, Object> authInfo = new HashMap<>();
        authInfo.put(ResourceResolverFactory.SUBSERVICE, SERVICE_USER);

        try (ResourceResolver resourceResolver = resourceResolverFactory.getServiceResourceResolver(authInfo)) {

            // Get AEM KeyStore and TrustStore
            KeyStore aemKeyStore = getAEMKeyStore(resourceResolver);
            KeyStore aemTrustStore = getAEMTrustStore(resourceResolver);

            if (aemKeyStore == null) {
                LOG.error("KeyStore not found for user: {}", keystoreUser);
                return Optional.empty();
            }

            // Build SSL context with mTLS
            SSLContextBuilder sslBuilder = new SSLContextBuilder();

            // Load client certificate from KeyStore
            sslBuilder.loadKeyMaterial(aemKeyStore, keystorePassword.toCharArray());

            // Load TrustStore for server certificate validation
            if (aemTrustStore != null) {
                sslBuilder.loadTrustMaterial(aemTrustStore, null);
            } else {
                LOG.warn("TrustStore not found, using default trust manager");
            }

            SSLContext sslContext = sslBuilder.build();

            // For development with self-signed certs, use NoopHostnameVerifier
            // In production, use default hostname verifier: SSLConnectionSocketFactory.getDefaultHostnameVerifier()
            SSLConnectionSocketFactory sslSocketFactory = new SSLConnectionSocketFactory(
                sslContext,
                NoopHostnameVerifier.INSTANCE
            );

            // Build HTTP client with mTLS
            HttpClientBuilder httpClientBuilder = HttpClientBuilder.create()
                .setSSLSocketFactory(sslSocketFactory);

            try (CloseableHttpClient httpClient = httpClientBuilder.build()) {
                HttpGet request = new HttpGet(endpoint);
                request.setHeader("Accept", "application/json");

                try (CloseableHttpResponse response = httpClient.execute(request)) {
                    int statusCode = response.getStatusLine().getStatusCode();
                    LOG.debug("Response code: {}", statusCode);

                    if (statusCode == 200) {
                        String responseBody = EntityUtils.toString(response.getEntity());
                        LOG.debug("Response body: {}", responseBody);

                        FormSchema schema = OBJECT_MAPPER.readValue(responseBody, FormSchema.class);
                        LOG.info("Successfully fetched schema for form: {}", formName);
                        return Optional.of(schema);

                    } else if (statusCode == 404) {
                        LOG.warn("Form not found: {}", formName);
                        return Optional.empty();

                    } else {
                        LOG.error("Unexpected response code: {} for form: {}", statusCode, formName);
                        return Optional.empty();
                    }
                }
            }

        } catch (LoginException e) {
            LOG.error("Failed to get service resource resolver", e);
            return Optional.empty();
        } catch (Exception e) {
            LOG.error("Error fetching form schema for: " + formName, e);
            return Optional.empty();
        }
    }

    @Override
    public boolean isServiceAvailable() {
        String endpoint = serviceUrl + apiPath;
        LOG.debug("Checking service availability at: {}", endpoint);

        Map<String, Object> authInfo = new HashMap<>();
        authInfo.put(ResourceResolverFactory.SUBSERVICE, SERVICE_USER);

        try (ResourceResolver resourceResolver = resourceResolverFactory.getServiceResourceResolver(authInfo)) {

            KeyStore aemKeyStore = getAEMKeyStore(resourceResolver);
            KeyStore aemTrustStore = getAEMTrustStore(resourceResolver);

            if (aemKeyStore == null) {
                LOG.warn("KeyStore not available");
                return false;
            }

            SSLContextBuilder sslBuilder = new SSLContextBuilder();
            sslBuilder.loadKeyMaterial(aemKeyStore, keystorePassword.toCharArray());

            if (aemTrustStore != null) {
                sslBuilder.loadTrustMaterial(aemTrustStore, null);
            }

            SSLContext sslContext = sslBuilder.build();
            SSLConnectionSocketFactory sslSocketFactory = new SSLConnectionSocketFactory(
                sslContext,
                NoopHostnameVerifier.INSTANCE
            );

            HttpClientBuilder httpClientBuilder = HttpClientBuilder.create()
                .setSSLSocketFactory(sslSocketFactory);

            try (CloseableHttpClient httpClient = httpClientBuilder.build()) {
                HttpGet request = new HttpGet(endpoint);

                try (CloseableHttpResponse response = httpClient.execute(request)) {
                    int statusCode = response.getStatusLine().getStatusCode();
                    boolean available = statusCode >= 200 && statusCode < 300;
                    LOG.debug("Service availability check: {}", available);
                    return available;
                }
            }

        } catch (Exception e) {
            LOG.debug("Service not available: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Get AEM KeyStore for the configured user.
     * The KeyStore contains the client certificate for mTLS.
     */
    private KeyStore getAEMKeyStore(ResourceResolver resourceResolver) {
        try {
            KeyStore keyStore = keyStoreService.getKeyStore(resourceResolver, keystoreUser);
            if (keyStore == null) {
                LOG.warn("KeyStore is null for user: {}", keystoreUser);
            } else {
                LOG.debug("Successfully retrieved KeyStore for user: {}", keystoreUser);
            }
            return keyStore;
        } catch (Exception e) {
            LOG.error("Error retrieving KeyStore for user: " + keystoreUser, e);
            return null;
        }
    }

    /**
     * Get AEM TrustStore for server certificate validation.
     * The TrustStore contains trusted CA certificates.
     */
    private KeyStore getAEMTrustStore(ResourceResolver resourceResolver) {
        try {
            // If truststoreUser is configured, get it; otherwise use global trust store
            if (truststoreUser != null && !truststoreUser.isEmpty()) {
                KeyStore trustStore = keyStoreService.getTrustStore(resourceResolver);
                if (trustStore == null) {
                    LOG.warn("TrustStore is null");
                } else {
                    LOG.debug("Successfully retrieved TrustStore");
                }
                return trustStore;
            } else {
                // Use global trust store
                KeyStore trustStore = keyStoreService.getTrustStore(resourceResolver);
                LOG.debug("Using global TrustStore");
                return trustStore;
            }
        } catch (Exception e) {
            LOG.error("Error retrieving TrustStore", e);
            return null;
        }
    }
}
