package com.myNMsite.core.dao;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.myNMsite.core.services.DatabaseService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for form submissions.
 * Handles all database operations for form submission data.
 */
@Component(service = FormSubmissionDAO.class, immediate = true)
public class FormSubmissionDAO {

    private static final Logger LOG = LoggerFactory.getLogger(FormSubmissionDAO.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Reference
    private DatabaseService databaseService;

    /**
     * Save form submission to database.
     *
     * @param formName Form name
     * @param formData Form data as map
     * @param userAgent User agent string
     * @param ipAddress Client IP address
     * @return Submission ID if successful, -1 otherwise
     */
    public long saveFormSubmission(String formName, Map<String, Object> formData,
                                   String userAgent, String ipAddress) {
        String sql = "INSERT INTO form_submissions (form_name, form_data, user_agent, ip_address) " +
            "VALUES (?, ?::jsonb, ?, ?) " +
            "RETURNING id";

        try (Connection conn = databaseService.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            // Convert form data to JSON
            String jsonData = OBJECT_MAPPER.writeValueAsString(formData);

            stmt.setString(1, formName);
            stmt.setString(2, jsonData);
            stmt.setString(3, userAgent);
            stmt.setString(4, ipAddress);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    long id = rs.getLong("id");
                    LOG.info("Form submission saved with ID: {} for form: {}", id, formName);
                    return id;
                }
            }

        } catch (Exception e) {
            LOG.error("Error saving form submission for: " + formName, e);
        }

        return -1;
    }

    /**
     * Get form submission by ID.
     *
     * @param id Submission ID
     * @return Form submission data or null if not found
     */
    public Map<String, Object> getFormSubmission(long id) {
        String sql = "SELECT id, form_name, submission_date, form_data, user_agent, ip_address " +
            "FROM form_submissions " +
            "WHERE id = ?";

        try (Connection conn = databaseService.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToSubmission(rs);
                }
            }

        } catch (SQLException e) {
            LOG.error("Error retrieving form submission with ID: " + id, e);
        }

        return null;
    }

    /**
     * Get all submissions for a specific form.
     *
     * @param formName Form name
     * @param limit Maximum number of results
     * @param offset Offset for pagination
     * @return List of form submissions
     */
    public List<Map<String, Object>> getFormSubmissionsByName(String formName, int limit, int offset) {
        String sql = "SELECT id, form_name, submission_date, form_data, user_agent, ip_address " +
            "FROM form_submissions " +
            "WHERE form_name = ? " +
            "ORDER BY submission_date DESC " +
            "LIMIT ? OFFSET ?";

        List<Map<String, Object>> submissions = new ArrayList<>();

        try (Connection conn = databaseService.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, formName);
            stmt.setInt(2, limit);
            stmt.setInt(3, offset);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    submissions.add(mapResultSetToSubmission(rs));
                }
            }

        } catch (SQLException e) {
            LOG.error("Error retrieving submissions for form: " + formName, e);
        }

        return submissions;
    }

    /**
     * Get count of submissions for a specific form.
     *
     * @param formName Form name
     * @return Count of submissions
     */
    public long getSubmissionCount(String formName) {
        String sql = "SELECT COUNT(*) FROM form_submissions WHERE form_name = ?";

        try (Connection conn = databaseService.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, formName);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong(1);
                }
            }

        } catch (SQLException e) {
            LOG.error("Error counting submissions for form: " + formName, e);
        }

        return 0;
    }

    /**
     * Get all form submissions with pagination.
     *
     * @param limit Maximum number of results
     * @param offset Offset for pagination
     * @return List of all form submissions
     */
    public List<Map<String, Object>> getAllSubmissions(int limit, int offset) {
        String sql = "SELECT id, form_name, submission_date, form_data, user_agent, ip_address " +
            "FROM form_submissions " +
            "ORDER BY submission_date DESC " +
            "LIMIT ? OFFSET ?";

        List<Map<String, Object>> submissions = new ArrayList<>();

        try (Connection conn = databaseService.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, limit);
            stmt.setInt(2, offset);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    submissions.add(mapResultSetToSubmission(rs));
                }
            }

        } catch (SQLException e) {
            LOG.error("Error retrieving all submissions", e);
        }

        return submissions;
    }

    /**
     * Delete form submission by ID.
     *
     * @param id Submission ID
     * @return true if deleted, false otherwise
     */
    public boolean deleteFormSubmission(long id) {
        String sql = "DELETE FROM form_submissions WHERE id = ?";

        try (Connection conn = databaseService.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, id);
            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                LOG.info("Form submission deleted with ID: {}", id);
                return true;
            }

        } catch (SQLException e) {
            LOG.error("Error deleting form submission with ID: " + id, e);
        }

        return false;
    }

    /**
     * Map ResultSet to form submission map.
     */
    private Map<String, Object> mapResultSetToSubmission(ResultSet rs) throws SQLException {
        Map<String, Object> submission = new HashMap<>();

        submission.put("id", rs.getLong("id"));
        submission.put("formName", rs.getString("form_name"));
        submission.put("submissionDate", rs.getTimestamp("submission_date"));
        submission.put("userAgent", rs.getString("user_agent"));
        submission.put("ipAddress", rs.getString("ip_address"));

        // Parse JSON form data
        String jsonData = rs.getString("form_data");
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> formData = OBJECT_MAPPER.readValue(jsonData, Map.class);
            submission.put("formData", formData);
        } catch (Exception e) {
            LOG.warn("Failed to parse form_data JSON for submission ID: {}", rs.getLong("id"));
            submission.put("formData", new HashMap<>());
        }

        return submission;
    }
}
