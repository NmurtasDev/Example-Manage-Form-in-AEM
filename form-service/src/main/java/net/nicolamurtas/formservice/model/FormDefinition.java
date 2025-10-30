package net.nicolamurtas.formservice.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Represents a complete form definition.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FormDefinition {

    private String formName;
    private String title;
    private String description;
    private List<FormField> fields;
}
