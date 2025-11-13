/*
 *  Copyright 2015 Adobe Systems Incorporated
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package com.myNMsite.core.listeners;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import org.apache.sling.api.resource.ModifiableValueMap;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.ResourceResolverFactory;
import org.apache.sling.api.resource.observation.ResourceChange;
import org.apache.sling.api.resource.observation.ResourceChangeListener;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Listener per il componente Form Generator
 * Intercetta i salvataggi e genera automaticamente i componenti form
 */
@Component(
    service = ResourceChangeListener.class,
    immediate = true,
    property = {
        ResourceChangeListener.CHANGES + "=ADDED",
        ResourceChangeListener.CHANGES + "=CHANGED",
        ResourceChangeListener.PATHS + "=/content"
    }
)
public class FormGeneratorListener implements ResourceChangeListener {

    private static final Logger LOG = LoggerFactory.getLogger(FormGeneratorListener.class);
    private static final String FORM_GENERATOR_RESOURCE_TYPE = "myNMsite/components/formgenerator";

    @Reference
    private ResourceResolverFactory resolverFactory;

    @Override
    public void onChange(List<ResourceChange> changes) {
        LOG.debug("FormGeneratorListener - Processing {} resource changes", changes.size());

        Map<String, Object> serviceParams = new HashMap<>();
        serviceParams.put(ResourceResolverFactory.SUBSERVICE, "formGeneratorService");

        try (ResourceResolver resolver = resolverFactory.getServiceResourceResolver(serviceParams)) {

            for (ResourceChange change : changes) {
                String path = change.getPath();
                LOG.debug("Resource changed: {} - Type: {}", path, change.getType());

                Resource resource = resolver.getResource(path);
                if (resource != null && isFormGeneratorComponent(resource)) {

                    LOG.info("Form Generator component detected at: {}", path);

                    // Verifica se auto-generate è abilitato
                    ModifiableValueMap properties = resource.adaptTo(ModifiableValueMap.class);
                    if (properties != null) {
                        Boolean autoGenerate = properties.get("autoGenerate", Boolean.class);
                        String formCode = properties.get("formCode", String.class);

                        if (Boolean.TRUE.equals(autoGenerate) && formCode != null && !formCode.trim().isEmpty()) {
                            LOG.info("Auto-generating form components for: {}", path);
                            generateFormComponents(resolver, resource, formCode);
                        }
                    }
                }
            }

            resolver.commit();

        } catch (Exception e) {
            LOG.error("Error in FormGeneratorListener", e);
        }
    }

    /**
     * Verifica se la risorsa è un componente Form Generator
     */
    private boolean isFormGeneratorComponent(Resource resource) {
        String resourceType = resource.getResourceType();
        return FORM_GENERATOR_RESOURCE_TYPE.equals(resourceType);
    }

    /**
     * Genera i componenti form dal codice JSON
     */
    private void generateFormComponents(ResourceResolver resolver, Resource parentResource, String formCode) {
        try {
            JsonObject formJson = JsonParser.parseString(formCode).getAsJsonObject();

            if (formJson.has("fields") && formJson.get("fields").isJsonArray()) {
                JsonArray fields = formJson.getAsJsonArray("fields");
                int count = 0;

                // Prima, rimuovi i componenti esistenti (pulizia)
                cleanExistingComponents(parentResource);

                // Poi, crea i nuovi componenti
                for (int i = 0; i < fields.size(); i++) {
                    if (fields.get(i).isJsonObject()) {
                        JsonObject field = fields.get(i).getAsJsonObject();
                        createFormComponent(resolver, parentResource, field, count);
                        count++;
                    }
                }

                LOG.info("Generated {} form components at: {}", count, parentResource.getPath());
            }

        } catch (JsonSyntaxException e) {
            LOG.error("Invalid JSON format in formCode", e);
        } catch (Exception e) {
            LOG.error("Error generating form components", e);
        }
    }

    /**
     * Rimuove i componenti form esistenti
     */
    private void cleanExistingComponents(Resource parentResource) throws Exception {
        // Mantieni solo i child che non sono componenti form generati
        for (Resource child : parentResource.getChildren()) {
            String resourceType = child.getResourceType();
            if (resourceType != null && resourceType.startsWith("myNMsite/components/form/")) {
                // Rimuovi solo i componenti form generati automaticamente
                ModifiableValueMap props = child.adaptTo(ModifiableValueMap.class);
                if (props != null && Boolean.TRUE.equals(props.get("autoGenerated", Boolean.FALSE))) {
                    child.getResourceResolver().delete(child);
                    LOG.debug("Removed existing component: {}", child.getPath());
                }
            }
        }
    }

    /**
     * Crea un singolo componente form
     */
    private void createFormComponent(ResourceResolver resolver, Resource parentResource,
                                     JsonObject fieldConfig, int index) throws Exception {

        String type = fieldConfig.has("type") ? fieldConfig.get("type").getAsString() : "text";
        String name = fieldConfig.has("name") ? fieldConfig.get("name").getAsString() : "field_" + index;

        String resourceType = mapToResourceType(type);

        String nodeName = "generated_" + name.replaceAll("[^a-zA-Z0-9_]", "_") + "_" + index;
        Map<String, Object> properties = new HashMap<>();
        properties.put("sling:resourceType", resourceType);
        properties.put("name", name);
        properties.put("autoGenerated", true); // Marca come auto-generato

        // Proprietà dal JSON
        if (fieldConfig.has("title")) {
            properties.put("jcr:title", fieldConfig.get("title").getAsString());
        }
        if (fieldConfig.has("value")) {
            properties.put("value", fieldConfig.get("value").getAsString());
        }
        if (fieldConfig.has("required")) {
            properties.put("required", fieldConfig.get("required").getAsBoolean());
        }
        if (fieldConfig.has("helpMessage")) {
            properties.put("helpMessage", fieldConfig.get("helpMessage").getAsString());
        }

        resolver.create(parentResource, nodeName, properties);
        LOG.debug("Created component: {} with type: {}", nodeName, resourceType);
    }

    /**
     * Mappa il tipo del campo al resource type AEM
     */
    private String mapToResourceType(String type) {
        switch (type.toLowerCase()) {
            case "text":
            case "email":
            case "tel":
            case "number":
            case "password":
            case "textarea":
                return "myNMsite/components/form/text";
            case "button":
            case "submit":
                return "myNMsite/components/form/button";
            case "select":
            case "dropdown":
            case "radio":
            case "checkbox":
                return "myNMsite/components/form/options";
            case "hidden":
                return "myNMsite/components/form/hidden";
            default:
                return "myNMsite/components/form/text";
        }
    }
}
