package com.myNMsite.core.processors;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.myNMsite.core.models.FormSchema;
import com.myNMsite.core.services.FormSchemaService;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.resource.*;
import org.apache.sling.servlets.post.Modification;
import org.apache.sling.servlets.post.SlingPostProcessor;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * Sling POST Processor that auto-populates form fields when form component dialog is saved.
 *
 * Triggered automatically by Sling when a POST request is made to save the form component dialog.
 * If the 'autoPopulate' checkbox is true, it fetches the form schema and creates field components
 * in the parsys automatically.
 */
@Component(
    service = SlingPostProcessor.class,
    immediate = true,
    property = {
        "service.ranking:Integer=1000"
    }
)
public class FormFieldsAutoPopulateProcessor implements SlingPostProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(FormFieldsAutoPopulateProcessor.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Reference
    private FormSchemaService formSchemaService;

    @Override
    public void process(SlingHttpServletRequest request, List<Modification> modifications) {

        // Get the resource being modified
        Resource resource = request.getResource();
        if (resource == null) {
            return;
        }

        LOG.debug("SlingPostProcessor triggered for: {}", resource.getPath());

        // Check if this is a form component being saved
        String resourceType = resource.getResourceType();
        if (resourceType == null || !resourceType.contains("/form/container")) {
            LOG.debug("Not a form container component, skipping");
            return;
        }

        // Get POST parameters
        String autoPopulateParam = request.getParameter("./autoPopulate");
        String formNameParam = request.getParameter("./formName");

        LOG.info("Form component POST - autoPopulate: {}, formName: {}", autoPopulateParam, formNameParam);

        // Check if auto-populate is enabled
        if (!"true".equals(autoPopulateParam) && !"on".equals(autoPopulateParam)) {
            LOG.debug("Auto-populate not enabled, skipping field generation");
            return;
        }

        if (formNameParam == null || formNameParam.trim().isEmpty()) {
            LOG.warn("Form name is empty, cannot populate fields");
            return;
        }

        try {
            // Fetch form schema from microservice
            Optional<FormSchema> schemaOpt = formSchemaService.getFormSchema(formNameParam);

            if (schemaOpt.isEmpty()) {
                LOG.error("Form schema not found for: {}", formNameParam);
                return;
            }

            FormSchema schema = schemaOpt.get();
            LOG.info("Found form schema '{}' with {} fields", schema.getFormName(), schema.getFields().size());

            // Get resource resolver
            ResourceResolver resolver = request.getResourceResolver();

            // Refresh the resource to get latest state after dialog save
            resolver.refresh();
            resource = resolver.getResource(resource.getPath());

            if (resource == null) {
                LOG.error("Resource no longer exists after refresh");
                return;
            }

            // Find or create the parsys (fieldsContainer)
            Resource parsysResource = getOrCreateParsys(resource, resolver);

            // Clear existing fields
            clearExistingFields(parsysResource, resolver);

            // Create field components for each field in schema
            int createdFields = createFieldComponents(parsysResource, schema, resolver);

            // Save the schema as JSON in the form component
            saveSchemaToComponent(resource, schema, resolver);

            // Commit changes
            resolver.commit();

            LOG.info("Successfully auto-populated {} fields for form '{}'", createdFields, formNameParam);

        } catch (Exception e) {
            LOG.error("Error during form fields auto-population", e);
        }
    }

    /**
     * Get or create the parsys container for form fields.
     */
    private Resource getOrCreateParsys(Resource formResource, ResourceResolver resolver)
            throws PersistenceException {

        Resource parsys = formResource.getChild("fieldsContainer");

        if (parsys == null) {
            LOG.debug("Creating fieldsContainer parsys at: {}", formResource.getPath());

            Map<String, Object> properties = new HashMap<>();
            properties.put("jcr:primaryType", "nt:unstructured");
            properties.put("sling:resourceType", "wcm/foundation/components/parsys");

            parsys = resolver.create(formResource, "fieldsContainer", properties);
        }

        return parsys;
    }

    /**
     * Clear existing field components from parsys.
     */
    private void clearExistingFields(Resource parsysResource, ResourceResolver resolver)
            throws PersistenceException {

        List<Resource> toDelete = new ArrayList<>();

        for (Resource child : parsysResource.getChildren()) {
            // Skip system nodes
            String name = child.getName();
            if (!name.startsWith("jcr:") && !name.startsWith("cq:") && !name.startsWith("rep:")) {
                toDelete.add(child);
            }
        }

        for (Resource resource : toDelete) {
            LOG.debug("Deleting existing field: {}", resource.getName());
            resolver.delete(resource);
        }

        LOG.debug("Cleared {} existing fields", toDelete.size());
    }

    /**
     * Create field components based on schema.
     */
    private int createFieldComponents(Resource parsysResource, FormSchema schema,
                                     ResourceResolver resolver) throws PersistenceException {

        int count = 0;

        for (FormSchema.FormFieldSchema field : schema.getFields()) {
            String nodeName = "field_" + field.getName() + "_" + System.currentTimeMillis();

            Map<String, Object> properties = new HashMap<>();
            properties.put("jcr:primaryType", "nt:unstructured");
            properties.put("sling:resourceType", field.getAemResourceType());

            // Set field properties
            properties.put("name", field.getName());
            properties.put("fieldName", field.getName());
            properties.put("label", field.getLabel());
            properties.put("fieldLabel", field.getLabel());
            properties.put("required", field.isRequired());
            properties.put("fieldType", field.getType());

            if (field.getPlaceholder() != null && !field.getPlaceholder().isEmpty()) {
                properties.put("placeholder", field.getPlaceholder());
                properties.put("emptyText", field.getPlaceholder());
            }

            if (field.getDefaultValue() != null && !field.getDefaultValue().isEmpty()) {
                properties.put("defaultValue", field.getDefaultValue());
                properties.put("value", field.getDefaultValue());
            }

            if (field.getHelpText() != null && !field.getHelpText().isEmpty()) {
                properties.put("helpText", field.getHelpText());
                properties.put("fieldDescription", field.getHelpText());
            }

            // Type-specific validation properties
            if (field.getMinLength() != null) {
                properties.put("minLength", field.getMinLength());
            }

            if (field.getMaxLength() != null) {
                properties.put("maxLength", field.getMaxLength());
            }

            if (field.getMin() != null) {
                properties.put("min", field.getMin());
            }

            if (field.getMax() != null) {
                properties.put("max", field.getMax());
            }

            if (field.getPattern() != null && !field.getPattern().isEmpty()) {
                properties.put("pattern", field.getPattern());
                properties.put("constraint", field.getPattern());
            }

            // Create the field component
            Resource fieldResource = resolver.create(parsysResource, nodeName, properties);
            LOG.debug("Created field: {} (type: {}, resourceType: {})",
                field.getName(), field.getType(), field.getAemResourceType());

            // For SELECT and RADIO_GROUP, create options as child nodes
            if (field.getOptions() != null && !field.getOptions().isEmpty()) {
                createOptionsNode(fieldResource, field.getOptions(), resolver);
            }

            count++;
        }

        return count;
    }

    /**
     * Create options node for SELECT and RADIO fields.
     */
    private void createOptionsNode(Resource fieldResource, List<FormSchema.FieldOption> options,
                                   ResourceResolver resolver) throws PersistenceException {

        Map<String, Object> optionsProps = new HashMap<>();
        optionsProps.put("jcr:primaryType", "nt:unstructured");

        Resource optionsNode = resolver.create(fieldResource, "options", optionsProps);

        int index = 1;
        for (FormSchema.FieldOption option : options) {
            Map<String, Object> optionProps = new HashMap<>();
            optionProps.put("jcr:primaryType", "nt:unstructured");
            optionProps.put("value", option.getValue());
            optionProps.put("text", option.getLabel());

            if (option.isSelected()) {
                optionProps.put("selected", true);
            }

            resolver.create(optionsNode, "option" + index, optionProps);
            index++;
        }

        LOG.debug("Created {} options for field", options.size());
    }

    /**
     * Save the complete form schema as JSON in the form component.
     */
    private void saveSchemaToComponent(Resource formResource, FormSchema schema,
                                      ResourceResolver resolver) throws PersistenceException {

        try {
            String schemaJson = OBJECT_MAPPER.writeValueAsString(schema);

            ModifiableValueMap properties = formResource.adaptTo(ModifiableValueMap.class);
            if (properties != null) {
                properties.put("formSchema", schemaJson);
                properties.put("formName", schema.getFormName());
                properties.put("formTitle", schema.getTitle());

                if (schema.getDescription() != null) {
                    properties.put("formDescription", schema.getDescription());
                }

                LOG.debug("Saved form schema JSON to component at: {}", formResource.getPath());
            } else {
                LOG.error("Could not adapt resource to ModifiableValueMap");
            }
        } catch (Exception e) {
            LOG.error("Failed to serialize schema to JSON", e);
            throw new PersistenceException("Failed to save schema", e);
        }
    }
}
