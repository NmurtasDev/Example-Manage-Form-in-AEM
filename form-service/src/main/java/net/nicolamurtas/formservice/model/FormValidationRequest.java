package net.nicolamurtas.formservice.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Request object for form validation.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FormValidationRequest {

    private String formName;
    private Map<String, Object> formData;
}
