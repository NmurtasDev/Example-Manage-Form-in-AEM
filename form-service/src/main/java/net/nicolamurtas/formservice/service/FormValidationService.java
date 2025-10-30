package net.nicolamurtas.formservice.service;

import net.nicolamurtas.formservice.model.*;
import net.nicolamurtas.formservice.repository.FormRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Service for validating form data against form definitions.
 */
@Service
public class FormValidationService {

    private final FormRepository formRepository;

    public FormValidationService(FormRepository formRepository) {
        this.formRepository = formRepository;
    }

    /**
     * Validates form data against the form definition.
     */
    public FormValidationResponse validate(FormValidationRequest request) {
        Map<String, List<String>> errors = new HashMap<>();

        // Find form definition
        Optional<FormDefinition> formDefOpt = formRepository.findByName(request.getFormName());
        if (formDefOpt.isEmpty()) {
            errors.put("formName", List.of("Form not found: " + request.getFormName()));
            return FormValidationResponse.builder()
                .valid(false)
                .message("Form definition not found")
                .errors(errors)
                .build();
        }

        FormDefinition formDef = formDefOpt.get();
        Map<String, Object> formData = request.getFormData();

        // Validate each field
        for (FormField field : formDef.getFields()) {
            List<String> fieldErrors = validateField(field, formData.get(field.getName()));
            if (!fieldErrors.isEmpty()) {
                errors.put(field.getName(), fieldErrors);
            }
        }

        boolean isValid = errors.isEmpty();
        String message = isValid ? "Form is valid" : "Form contains errors";

        return FormValidationResponse.builder()
            .valid(isValid)
            .message(message)
            .errors(errors)
            .build();
    }

    /**
     * Validates a single field value.
     */
    private List<String> validateField(FormField field, Object value) {
        List<String> errors = new ArrayList<>();

        // Check required
        if (field.isRequired()) {
            if (value == null || (value instanceof String && ((String) value).trim().isEmpty())) {
                errors.add(field.getLabel() + " is required");
                return errors; // Stop further validation if required field is missing
            }
        }

        // If value is null and not required, skip further validation
        if (value == null) {
            return errors;
        }

        String stringValue = value.toString().trim();

        // Validate based on type
        switch (field.getType()) {
            case TEXT, TEXTAREA -> validateTextField(field, stringValue, errors);
            case EMAIL -> validateEmailField(field, stringValue, errors);
            case NUMBER -> validateNumberField(field, value, errors);
            case SELECT, RADIO, RADIO_GROUP -> validateOptionField(field, stringValue, errors);
        }

        return errors;
    }

    private void validateTextField(FormField field, String value, List<String> errors) {
        // Min length
        if (field.getMinLength() != null && value.length() < field.getMinLength()) {
            errors.add(field.getLabel() + " must be at least " + field.getMinLength() + " characters");
        }

        // Max length
        if (field.getMaxLength() != null && value.length() > field.getMaxLength()) {
            errors.add(field.getLabel() + " must not exceed " + field.getMaxLength() + " characters");
        }

        // Pattern
        if (field.getPattern() != null && !value.matches(field.getPattern())) {
            errors.add(field.getLabel() + " format is invalid");
        }
    }

    private void validateEmailField(FormField field, String value, List<String> errors) {
        String emailPattern = field.getPattern() != null
            ? field.getPattern()
            : "^[A-Za-z0-9+_.-]+@(.+)$";

        if (!Pattern.matches(emailPattern, value)) {
            errors.add(field.getLabel() + " must be a valid email address");
        }
    }

    private void validateNumberField(FormField field, Object value, List<String> errors) {
        try {
            int numValue;
            if (value instanceof Number) {
                numValue = ((Number) value).intValue();
            } else {
                numValue = Integer.parseInt(value.toString());
            }

            // Min value
            if (field.getMin() != null && numValue < field.getMin()) {
                errors.add(field.getLabel() + " must be at least " + field.getMin());
            }

            // Max value
            if (field.getMax() != null && numValue > field.getMax()) {
                errors.add(field.getLabel() + " must not exceed " + field.getMax());
            }
        } catch (NumberFormatException e) {
            errors.add(field.getLabel() + " must be a valid number");
        }
    }

    private void validateOptionField(FormField field, String value, List<String> errors) {
        if (field.getOptions() == null || field.getOptions().isEmpty()) {
            return;
        }

        // Check if value is in options
        boolean validOption = field.getOptions().stream()
            .anyMatch(opt -> opt.getValue().equals(value));

        if (!validOption) {
            errors.add(field.getLabel() + " has an invalid selection");
        }
    }
}
