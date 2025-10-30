package com.myNMsite.core.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Model representing a form schema from the Form Service.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class FormSchema {

    @JsonProperty("formName")
    private String formName;

    @JsonProperty("title")
    private String title;

    @JsonProperty("description")
    private String description;

    @JsonProperty("fields")
    private List<FormFieldSchema> fields;

    // Getters and Setters
    public String getFormName() {
        return formName;
    }

    public void setFormName(String formName) {
        this.formName = formName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<FormFieldSchema> getFields() {
        return fields;
    }

    public void setFields(List<FormFieldSchema> fields) {
        this.fields = fields;
    }

    /**
     * Model for individual form field.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FormFieldSchema {

        @JsonProperty("name")
        private String name;

        @JsonProperty("label")
        private String label;

        @JsonProperty("type")
        private String type;

        @JsonProperty("required")
        private boolean required;

        @JsonProperty("placeholder")
        private String placeholder;

        @JsonProperty("defaultValue")
        private String defaultValue;

        @JsonProperty("options")
        private List<FieldOption> options;

        @JsonProperty("pattern")
        private String pattern;

        @JsonProperty("minLength")
        private Integer minLength;

        @JsonProperty("maxLength")
        private Integer maxLength;

        @JsonProperty("min")
        private Integer min;

        @JsonProperty("max")
        private Integer max;

        @JsonProperty("helpText")
        private String helpText;

        // Getters and Setters
        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public boolean isRequired() {
            return required;
        }

        public void setRequired(boolean required) {
            this.required = required;
        }

        public String getPlaceholder() {
            return placeholder;
        }

        public void setPlaceholder(String placeholder) {
            this.placeholder = placeholder;
        }

        public String getDefaultValue() {
            return defaultValue;
        }

        public void setDefaultValue(String defaultValue) {
            this.defaultValue = defaultValue;
        }

        public List<FieldOption> getOptions() {
            return options;
        }

        public void setOptions(List<FieldOption> options) {
            this.options = options;
        }

        public String getPattern() {
            return pattern;
        }

        public void setPattern(String pattern) {
            this.pattern = pattern;
        }

        public Integer getMinLength() {
            return minLength;
        }

        public void setMinLength(Integer minLength) {
            this.minLength = minLength;
        }

        public Integer getMaxLength() {
            return maxLength;
        }

        public void setMaxLength(Integer maxLength) {
            this.maxLength = maxLength;
        }

        public Integer getMin() {
            return min;
        }

        public void setMin(Integer min) {
            this.min = min;
        }

        public Integer getMax() {
            return max;
        }

        public void setMax(Integer max) {
            this.max = max;
        }

        public String getHelpText() {
            return helpText;
        }

        public void setHelpText(String helpText) {
            this.helpText = helpText;
        }

        /**
         * Map AEM resource type based on field type.
         */
        public String getAemResourceType() {
            if (type == null) {
                return "myNMsite/components/form/textfield";
            }

            String upperType = type.toUpperCase();
            switch (upperType) {
                case "TEXT":
                    return "myNMsite/components/form/textfield";
                case "EMAIL":
                    return "myNMsite/components/form/emailfield";
                case "NUMBER":
                    return "myNMsite/components/form/numberfield";
                case "TEXTAREA":
                    return "myNMsite/components/form/textarea";
                case "SELECT":
                    return "myNMsite/components/form/selectfield";
                case "RADIO":
                case "RADIO_GROUP":
                    return "myNMsite/components/form/radiogroup";
                case "CHECKBOX":
                    return "myNMsite/components/form/checkboxfield";
                case "DATE":
                    return "myNMsite/components/form/datefield";
                default:
                    return "myNMsite/components/form/textfield";
            }
        }
    }

    /**
     * Model for field options (select, radio, etc.).
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FieldOption {

        @JsonProperty("value")
        private String value;

        @JsonProperty("label")
        private String label;

        @JsonProperty("selected")
        private boolean selected;

        // Getters and Setters
        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public boolean isSelected() {
            return selected;
        }

        public void setSelected(boolean selected) {
            this.selected = selected;
        }
    }
}
