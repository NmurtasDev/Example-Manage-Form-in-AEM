package net.nicolamurtas.formservice.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Response object for form validation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FormValidationResponse {

    private boolean valid;
    private String message;
    private Map<String, List<String>> errors;
}
