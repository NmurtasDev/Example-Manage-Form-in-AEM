package com.myNMsite.core.servlets;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.myNMsite.core.dao.FormSubmissionDAO;
import com.myNMsite.core.models.FormSchema;
import com.myNMsite.core.services.DatabaseService;
import com.myNMsite.core.services.FormSchemaService;
import org.apache.commons.text.StringEscapeUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;

/**
 * Test Servlet for form submission that saves data to PostgreSQL.
 * This servlet validates form data and stores it in the database.
 *
 * Endpoint: /content/path/to/form.submitdb.html
 */
@Component(
    service = Servlet.class,
    property = {
        "sling.servlet.methods=POST",
        "sling.servlet.selectors=submitdb",
        "sling.servlet.extensions=html",
        "sling.servlet.resourceTypes=myNMsite/components/form/container"
    }
)
public class FormSubmissionTestServlet extends SlingAllMethodsServlet {

    private static final Logger LOG = LoggerFactory.getLogger(FormSubmissionTestServlet.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Reference
    private FormSchemaService formSchemaService;

    @Reference
    private DatabaseService databaseService;

    @Reference
    private FormSubmissionDAO formSubmissionDAO;

    @Override
    protected void doPost(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws IOException {

        LOG.info("FormSubmissionTestServlet - Form submission received for: {}", request.getResource().getPath());

        try {
            // Check database availability
            if (!databaseService.isDatabaseAvailable()) {
                sendErrorResponse(response, "Database is not available", HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                return;
            }

            // Get form name and schema
            String formName = request.getParameter("formName");
            String formSchemaJson = request.getParameter("formSchema");

            if (formName == null || formName.trim().isEmpty()) {
                sendErrorResponse(response, "Form name is required", HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            // Fetch schema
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

            // Get client info
            String userAgent = request.getHeader("User-Agent");
            String ipAddress = getClientIpAddress(request);

            // Save to database
            long submissionId = formSubmissionDAO.saveFormSubmission(
                formName,
                formData,
                userAgent,
                ipAddress
            );

            if (submissionId > 0) {
                // Success - send response
                LOG.info("Form submission saved to database with ID: {}", submissionId);

                // Get redirect URL or send JSON response
                String redirectUrl = request.getParameter(":redirect");
                if (redirectUrl != null && !redirectUrl.isEmpty()) {
                    response.sendRedirect(redirectUrl + "?success=true&submissionId=" + submissionId);
                } else {
                    sendSuccessResponse(response, "Form submitted successfully", submissionId);
                }
            } else {
                sendErrorResponse(response, "Failed to save form submission to database",
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            }

        } catch (Exception e) {
            LOG.error("Error processing form submission", e);
            sendErrorResponse(response, "Internal server error: " + e.getMessage(),
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doGet(SlingHttpServletRequest request, SlingHttpServletResponse response)
            throws IOException {

        LOG.info("FormSubmissionTestServlet - GET request for database stats");

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            Map<String, Object> stats = new HashMap<>();

            // Database status
            stats.put("databaseAvailable", databaseService.isDatabaseAvailable());

            // Get form name from query param
            String formName = request.getParameter("formName");
            if (formName != null && !formName.isEmpty()) {
                long count = formSubmissionDAO.getSubmissionCount(formName);
                stats.put("formName", formName);
                stats.put("submissionCount", count);

                // Get recent submissions
                List<Map<String, Object>> recentSubmissions =
                    formSubmissionDAO.getFormSubmissionsByName(formName, 10, 0);
                stats.put("recentSubmissions", recentSubmissions);
            } else {
                // Get all recent submissions
                List<Map<String, Object>> allSubmissions =
                    formSubmissionDAO.getAllSubmissions(20, 0);
                stats.put("totalSubmissions", allSubmissions.size());
                stats.put("recentSubmissions", allSubmissions);
            }

            response.getWriter().write(OBJECT_MAPPER.writeValueAsString(stats));
            response.setStatus(HttpServletResponse.SC_OK);

        } catch (Exception e) {
            LOG.error("Error retrieving database stats", e);
            sendErrorResponse(response, "Error retrieving stats: " + e.getMessage(),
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

        value = value.trim();

        switch (type.toUpperCase()) {
            case "EMAIL":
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
                return StringEscapeUtils.escapeHtml4(value);

            default:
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

            // Basic validation by type
            switch (field.getType().toUpperCase()) {
                case "EMAIL":
                    if (!stringValue.matches("^[a-z0-9@._-]+$")) {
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
                    break;
            }
        }

        return errors;
    }

    /**
     * Get client IP address.
     */
    private String getClientIpAddress(SlingHttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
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
     * Send success response with submission ID.
     */
    private void sendSuccessResponse(SlingHttpServletResponse response, String message, long submissionId)
            throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> successResponse = new HashMap<>();
        successResponse.put("success", true);
        successResponse.put("message", message);
        successResponse.put("submissionId", submissionId);

        response.getWriter().write(OBJECT_MAPPER.writeValueAsString(successResponse));
    }
}
