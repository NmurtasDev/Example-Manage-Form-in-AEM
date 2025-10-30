package com.myNMsite.core.servlets;

import com.adobe.granite.keystore.KeyStoreService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.myNMsite.core.config.FormServiceConfiguration;
import com.myNMsite.core.models.FormSchema;
import com.myNMsite.core.services.FormSchemaService;
import org.apache.commons.text.StringEscapeUtils;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.ssl.SSLContextBuilder;
import org.apache.http.util.EntityUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.resource.LoginException;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.Designate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.net.ssl.SSLContext;
import javax.servlet.Servlet;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.KeyStore;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Servlet for handling form submission.
 * Validates form data against schema, sanitizes inputs, and forwards to backend microservice with mTLS.
 */
@Component(
    service = Servlet.class,
    property = {
        "sling.servlet.methods=POST",
        "sling.servlet.selectors=submit",
        "sling.servlet.extensions=html",
        "sling.servlet.resourceTypes=myNMsite/components/form/container"
    }
)
@Designate(ocd = FormServiceConfiguration.class)
public class FormSubmissionServlet extends SlingAllMethodsServlet {

    private static final Logger LOG = LoggerFactory.getLogger(FormSubmissionServlet.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String SERVICE_USER = "formServiceUser";

    @Reference
    private FormSchemaService formSchemaService;

    @Reference
    private KeyStoreService keyStoreService;

    @Reference
    private ResourceResolverFactory resourceResolverFactory;

    private String serviceUrl;
    private String apiPath;
    private String keystoreUser;
    private String keystorePassword;

    @Activate
    @Modified
    protected void activate(FormServiceConfiguration config) {
        this.serviceUrl = config.serviceUrl();
        this.apiPath = config.apiPath();
        this.keystoreUser = config.keystoreUser();
        this.keystorePassword = config.keystorePassword();
        LOG.info("FormSubmissionServlet activated with backend URL: {}", serviceUrl);
    }

    @Override
    protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws IOException {

        LOG.info("Form submission received for: {}", request.getResource().getPath());

        try {
            // Get form name and schema from request
            String formName = request.getParameter("formName");
            String formSchemaJson = request.getParameter("formSchema");

            if (formName == null || formName.trim().isEmpty()) {
                sendErrorResponse(response, "Form name is required", HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            // Fetch schema from service or use embedded schema
            FormSchema schema = null;
            if (formSchemaJson != null && !formSchemaJson.trim().isEmpty()) {
                try {
                    schema = OBJECT_MAPPER.readValue(formSchemaJson, FormSchema.class);
                    LOG.debug("Using embedded form schema");
                } catch (Exception e) {
                    LOG.warn("Failed to parse embedded schema, fetching from service", e);
                }
            }

            if (schema == null) {
                Optional<FormSchema> schemaOpt = formSchemaService.getFormSchema(formName);
                if (schemaOpt.isEmpty()) {
                    sendErrorResponse(response, "Form schema not found for: " + formName,
                        HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                schema = schemaOpt.get();
            }

            // Extract and sanitize form data
            Map<String, Object> formData = extractFormData(request, schema);

            // Validate form data
            List<String> validationErrors = validateFormData(formData, schema);
            if (!validationErrors.isEmpty()) {
                sendValidationErrorResponse(response, validationErrors);
                return;
            }

            // Send to backend microservice
            boolean success = submitToBackend(formName, formData);

            if (success) {
                // Get redirect URL
                String redirectUrl = request.getParameter(":redirect");
                if (redirectUrl != null && !redirectUrl.isEmpty()) {
                    response.sendRedirect(redirectUrl);
                } else {
                    sendSuccessResponse(response, "Form submitted successfully");
                }
            } else {
                sendErrorResponse(response, "Failed to submit form to backend",
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }

        } catch (Exception e) {
            LOG.error("Error processing form submission", e);
            sendErrorResponse(response, "Internal server error",
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Extract and sanitize form data from request.
     */
    private Map<String, Object> extractFormData(SlingHttpServletRequest request, FormSchema schema) {
        Map<String, Object> formData = new HashMap<>();

        for (FormSchema.FormFieldSchema field : schema.getFields()) {
            String fieldName = field.getName();
            String rawValue = request.getParameter(fieldName);

            if (rawValue != null) {
                // Sanitize based on field type
                Object sanitizedValue = sanitizeValue(rawValue, field.getType());
                formData.put(fieldName, sanitizedValue);
                LOG.debug("Field '{}' = '{}'", fieldName, sanitizedValue);
            }
        }

        return formData;
    }

    /**
     * Sanitize value based on field type.
     */
    private Object sanitizeValue(String value, String type) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        // Remove leading/trailing whitespace
        value = value.trim();

        switch (type.toUpperCase()) {
            case "EMAIL":
                // Basic email sanitization
                return value.toLowerCase().replaceAll("[^a-z0-9@._-]", "");

            case "NUMBER":
                try {
                    return Integer.parseInt(value);
                } catch (NumberFormatException e) {
                    LOG.warn("Invalid number format: {}", value);
                    return null;
                }

            case "TEXT":
            case "TEXTAREA":
                // HTML escape to prevent XSS
                return StringEscapeUtils.escapeHtml4(value);

            default:
                // Default: HTML escape
                return StringEscapeUtils.escapeHtml4(value);
        }
    }

    /**
     * Validate form data against schema.
     */
    private List<String> validateFormData(Map<String, Object> formData, FormSchema schema) {
        List<String> errors = new ArrayList<>();

        for (FormSchema.FormFieldSchema field : schema.getFields()) {
            Object value = formData.get(field.getName());

            // Check required fields
            if (field.isRequired() && (value == null || value.toString().isEmpty())) {
                errors.add(field.getLabel() + " is required");
                continue;
            }

            if (value == null) {
                continue;
            }

            String stringValue = value.toString();

            // Validate based on field type
            switch (field.getType().toUpperCase()) {
                case "EMAIL":
                    if (!isValidEmail(stringValue)) {
                        errors.add(field.getLabel() + " must be a valid email address");
                    }
                    break;

                case "NUMBER":
                    if (value instanceof Integer) {
                        int numValue = (Integer) value;
                        if (field.getMin() != null && numValue < field.getMin()) {
                            errors.add(field.getLabel() + " must be at least " + field.getMin());
                        }
                        if (field.getMax() != null && numValue > field.getMax()) {
                            errors.add(field.getLabel() + " must be at most " + field.getMax());
                        }
                    }
                    break;

                case "TEXT":
                case "TEXTAREA":
                    if (field.getMinLength() != null && stringValue.length() < field.getMinLength()) {
                        errors.add(field.getLabel() + " must be at least " + field.getMinLength() + " characters");
                    }
                    if (field.getMaxLength() != null && stringValue.length() > field.getMaxLength()) {
                        errors.add(field.getLabel() + " must be at most " + field.getMaxLength() + " characters");
                    }
                    if (field.getPattern() != null && !stringValue.matches(field.getPattern())) {
                        errors.add(field.getLabel() + " format is invalid");
                    }
                    break;

                case "SELECT":
                case "RADIO":
                case "RADIO_GROUP":
                    // Validate that value is in allowed options
                    if (field.getOptions() != null && !field.getOptions().isEmpty()) {
                        boolean validOption = field.getOptions().stream()
                            .anyMatch(opt -> opt.getValue().equals(stringValue));
                        if (!validOption) {
                            errors.add(field.getLabel() + " has an invalid value");
                        }
                    }
                    break;
            }
        }

        return errors;
    }

    /**
     * Validate email format.
     */
    private boolean isValidEmail(String email) {
        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        Pattern pattern = Pattern.compile(emailRegex);
        return pattern.matcher(email).matches();
    }

    /**
     * Submit form data to backend microservice using mTLS.
     */
    private boolean submitToBackend(String formName, Map<String, Object> formData) {
        String endpoint = serviceUrl + apiPath + "/validate";
        LOG.debug("Submitting form data to: {}", endpoint);

        Map<String, Object> authInfo = new HashMap<>();
        authInfo.put(ResourceResolverFactory.SUBSERVICE, SERVICE_USER);

        try (ResourceResolver resourceResolver = resourceResolverFactory.getServiceResourceResolver(authInfo)) {

            // Get AEM KeyStore and TrustStore
            KeyStore aemKeyStore = getAEMKeyStore(resourceResolver);
            KeyStore aemTrustStore = getAEMTrustStore(resourceResolver);

            if (aemKeyStore == null) {
                LOG.error("KeyStore not found for user: {}", keystoreUser);
                return false;
            }

            // Build SSL context with mTLS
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

            // Build HTTP client with mTLS
            HttpClientBuilder httpClientBuilder = HttpClientBuilder.create()
                .setSSLSocketFactory(sslSocketFactory);

            try (CloseableHttpClient httpClient = httpClientBuilder.build()) {

                // Create request payload
                Map<String, Object> payload = new HashMap<>();
                payload.put("formName", formName);
                payload.put("data", formData);
                String jsonPayload = OBJECT_MAPPER.writeValueAsString(payload);

                // Create POST request
                HttpPost httpPost = new HttpPost(endpoint);
                httpPost.setHeader("Content-Type", "application/json");
                httpPost.setHeader("Accept", "application/json");
                httpPost.setEntity(new StringEntity(jsonPayload));

                try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                    int statusCode = response.getStatusLine().getStatusCode();
                    String responseBody = EntityUtils.toString(response.getEntity());

                    LOG.debug("Backend response code: {}, body: {}", statusCode, responseBody);

                    if (statusCode == 200) {
                        LOG.info("Form data successfully submitted to backend for form: {}", formName);
                        return true;
                    } else {
                        LOG.error("Backend validation failed with status: {}", statusCode);
                        return false;
                    }
                }
            }

        } catch (LoginException e) {
            LOG.error("Failed to get service resource resolver", e);
            return false;
        } catch (Exception e) {
            LOG.error("Error submitting to backend", e);
            return false;
        }
    }

    /**
     * Get AEM KeyStore for the configured user.
     */
    private KeyStore getAEMKeyStore(ResourceResolver resourceResolver) {
        try {
            return keyStoreService.getKeyStore(resourceResolver, keystoreUser);
        } catch (Exception e) {
            LOG.error("Error retrieving KeyStore", e);
            return null;
        }
    }

    /**
     * Get AEM TrustStore for server certificate validation.
     */
    private KeyStore getAEMTrustStore(ResourceResolver resourceResolver) {
        try {
            return keyStoreService.getTrustStore(resourceResolver);
        } catch (Exception e) {
            LOG.error("Error retrieving TrustStore", e);
            return null;
        }
    }

    /**
     * Send error response.
     */
    private void sendErrorResponse(SlingHttpServletResponse response, String message, int statusCode)
            throws IOException {
        response.setStatus(statusCode);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("success", false);
        errorResponse.put("error", message);

        response.getWriter().write(OBJECT_MAPPER.writeValueAsString(errorResponse));
    }

    /**
     * Send validation error response.
     */
    private void sendValidationErrorResponse(SlingHttpServletResponse response, List<String> errors)
            throws IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("success", false);
        errorResponse.put("validationErrors", errors);

        response.getWriter().write(OBJECT_MAPPER.writeValueAsString(errorResponse));
        LOG.info("Validation failed with {} errors", errors.size());
    }

    /**
     * Send success response.
     */
    private void sendSuccessResponse(SlingHttpServletResponse response, String message)
            throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> successResponse = new HashMap<>();
        successResponse.put("success", true);
        successResponse.put("message", message);

        response.getWriter().write(OBJECT_MAPPER.writeValueAsString(successResponse));
    }
}
