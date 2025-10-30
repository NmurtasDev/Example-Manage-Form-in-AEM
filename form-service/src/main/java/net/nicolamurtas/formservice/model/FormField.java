package net.nicolamurtas.formservice.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Represents a single form field with its properties.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FormField {

    private String name;
    private String label;
    private FieldType type;
    private boolean required;
    private String placeholder;
    private String defaultValue;

    // For SELECT, RADIO, RADIO_GROUP, CHECKBOX
    private List<Option> options;

    // Validation rules
    private String pattern;
    private Integer minLength;
    private Integer maxLength;
    private Integer min;
    private Integer max;

    private String helpText;

    /**
     * Represents an option for select, radio, checkbox fields.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Option {
        private String value;
        private String label;
        private boolean selected;
    }
}
