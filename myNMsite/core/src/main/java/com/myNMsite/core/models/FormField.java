package com.myNMsite.core.models;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.models.annotations.DefaultInjectionStrategy;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.ValueMapValue;
import org.apache.sling.models.annotations.injectorspecific.SlingObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sling Model for Form Field components.
 * Provides properties for rendering individual form fields.
 */
@Model(
    adaptables = {SlingHttpServletRequest.class, Resource.class},
    defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL
)
public class FormField {

    private static final Logger LOG = LoggerFactory.getLogger(FormField.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @ValueMapValue
    private String name;

    @ValueMapValue
    private String fieldName;

    @ValueMapValue
    private String label;

    @ValueMapValue
    private String fieldLabel;

    @ValueMapValue
    private Boolean required;

    @ValueMapValue
    private String fieldType;

    @ValueMapValue
    private String placeholder;

    @ValueMapValue
    private String emptyText;

    @ValueMapValue
    private String defaultValue;

    @ValueMapValue
    private String value;

    @ValueMapValue
    private String helpText;

    @ValueMapValue
    private String fieldDescription;

    @ValueMapValue
    private Integer minLength;

    @ValueMapValue
    private Integer maxLength;

    @ValueMapValue
    private Integer min;

    @ValueMapValue
    private Integer max;

    @ValueMapValue
    private String pattern;

    @ValueMapValue
    private String constraint;

    @SlingObject
    private Resource resource;

    private String id;
    private List<FieldOption> options;

    @PostConstruct
    protected void init() {
        // Generate unique ID for the field
        this.id = (getName() != null ? getName() : "field") + "-" + UUID.randomUUID().toString().substring(0, 8);

        // Load options from child nodes (for select and radio)
        loadOptions();
    }

    /**
     * Load options from child nodes structure created by auto-populate processor.
     */
    private void loadOptions() {
        this.options = new ArrayList<>();

        Resource optionsResource = resource.getChild("options");
        if (optionsResource != null) {
            for (Resource optionResource : optionsResource.getChildren()) {
                String optionValue = optionResource.getValueMap().get("value", String.class);
                String optionText = optionResource.getValueMap().get("text", String.class);
                Boolean selected = optionResource.getValueMap().get("selected", Boolean.class);

                if (optionValue != null && optionText != null) {
                    options.add(new FieldOption(optionValue, optionText, selected != null && selected));
                }
            }
        }

        LOG.debug("Loaded {} options for field {}", options.size(), getName());
    }

    // Getters with fallbacks for different property names

    public String getId() {
        return id;
    }

    public String getName() {
        return name != null ? name : fieldName;
    }

    public String getLabel() {
        return label != null ? label : fieldLabel;
    }

    public Boolean getRequired() {
        return required != null ? required : false;
    }

    public String getFieldType() {
        return fieldType;
    }

    public String getPlaceholder() {
        return placeholder != null ? placeholder : emptyText;
    }

    public String getDefaultValue() {
        return defaultValue != null ? defaultValue : value;
    }

    public String getHelpText() {
        return helpText != null ? helpText : fieldDescription;
    }

    public Integer getMinLength() {
        return minLength;
    }

    public Integer getMaxLength() {
        return maxLength;
    }

    public Integer getMin() {
        return min;
    }

    public Integer getMax() {
        return max;
    }

    public String getPattern() {
        return pattern != null ? pattern : constraint;
    }

    public List<FieldOption> getOptions() {
        return options;
    }

    /**
     * Inner class for field options.
     */
    public static class FieldOption {
        private String value;
        private String label;
        private boolean selected;

        public FieldOption(String value, String label, boolean selected) {
            this.value = value;
            this.label = label;
            this.selected = selected;
        }

        public String getValue() {
            return value;
        }

        public String getLabel() {
            return label;
        }

        public boolean isSelected() {
            return selected;
        }
    }
}
