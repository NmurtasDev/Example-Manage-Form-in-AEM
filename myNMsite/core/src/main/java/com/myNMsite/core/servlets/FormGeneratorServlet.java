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
package com.myNMsite.core.servlets;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.resource.ModifiableValueMap;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.apache.sling.api.resource.PersistenceException;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.propertytypes.ServiceDescription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.jcr.Node;
import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Servlet per generare dinamicamente i componenti form dal codice JSON/XML
 * Path: /bin/myNMsite/formgenerator
 */
@Component(
    service = Servlet.class,
    property = {
        "sling.servlet.paths=/bin/myNMsite/formgenerator",
        "sling.servlet.methods=POST"
    }
)
@ServiceDescription("Form Generator Servlet - Genera componenti form dinamicamente")
public class FormGeneratorServlet extends SlingAllMethodsServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(FormGeneratorServlet.class);

    @Override
    protected void doPost(final SlingHttpServletRequest request,
                         final SlingHttpServletResponse response) throws ServletException, IOException {

        LOG.info("FormGeneratorServlet - Generating form components");

        try {
            String formCode = request.getParameter("formCode");
            String resourcePath = request.getParameter("resourcePath");

            if (formCode == null || formCode.trim().isEmpty()) {
                sendErrorResponse(response, "Form code is required");
                return;
            }

            if (resourcePath == null || resourcePath.trim().isEmpty()) {
                sendErrorResponse(response, "Resource path is required");
                return;
            }

            ResourceResolver resolver = request.getResourceResolver();
            Resource formGeneratorResource = resolver.getResource(resourcePath);

            if (formGeneratorResource == null) {
                sendErrorResponse(response, "Resource not found: " + resourcePath);
                return;
            }

            // Parse il codice form e genera i componenti
            int componentsCreated = generateFormComponents(resolver, formGeneratorResource, formCode);

            // Salva le modifiche
            resolver.commit();

            // Risposta di successo
            JsonObject successResponse = new JsonObject();
            successResponse.addProperty("status", "success");
            successResponse.addProperty("message", "Form components generated successfully");
            successResponse.addProperty("componentsCreated", componentsCreated);

            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.setStatus(SlingHttpServletResponse.SC_OK);
            response.getWriter().write(successResponse.toString());

            LOG.info("FormGeneratorServlet - Generated {} components", componentsCreated);

        } catch (Exception e) {
            LOG.error("Error generating form components", e);
            sendErrorResponse(response, "Error: " + e.getMessage());
        }
    }

    /**
     * Genera i componenti form dal codice JSON
     *
     * @param resolver il resource resolver
     * @param parentResource la risorsa padre dove creare i componenti
     * @param formCode il codice JSON della form
     * @return il numero di componenti creati
     */
    private int generateFormComponents(ResourceResolver resolver, Resource parentResource, String formCode)
            throws PersistenceException {

        int count = 0;

        try {
            JsonObject formJson = JsonParser.parseString(formCode).getAsJsonObject();

            if (formJson.has("fields") && formJson.get("fields").isJsonArray()) {
                JsonArray fields = formJson.getAsJsonArray("fields");

                for (JsonElement fieldElement : fields) {
                    if (fieldElement.isJsonObject()) {
                        JsonObject field = fieldElement.getAsJsonObject();
                        createFormComponent(resolver, parentResource, field, count);
                        count++;
                    }
                }
            }

        } catch (JsonSyntaxException e) {
            LOG.error("Invalid JSON format", e);
            throw new PersistenceException("Invalid JSON format: " + e.getMessage());
        }

        return count;
    }

    /**
     * Crea un singolo componente form
     *
     * @param resolver il resource resolver
     * @param parentResource la risorsa padre
     * @param fieldConfig la configurazione del campo
     * @param index l'indice del campo
     */
    private void createFormComponent(ResourceResolver resolver, Resource parentResource,
                                     JsonObject fieldConfig, int index) throws PersistenceException {

        String type = fieldConfig.has("type") ? fieldConfig.get("type").getAsString() : "text";
        String name = fieldConfig.has("name") ? fieldConfig.get("name").getAsString() : "field_" + index;

        // Mappa il tipo al resource type AEM
        String resourceType = mapToResourceType(type);

        // Crea il nodo del componente
        String nodeName = name.replaceAll("[^a-zA-Z0-9_]", "_");
        Map<String, Object> properties = new HashMap<>();
        properties.put("sling:resourceType", resourceType);
        properties.put("name", name);

        // Aggiungi altre proprietà dal JSON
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

        // Crea la risorsa
        Resource componentResource = resolver.create(parentResource, nodeName, properties);
        LOG.debug("Created component: {} with type: {}", nodeName, resourceType);
    }

    /**
     * Mappa il tipo del campo al resource type AEM
     *
     * @param type il tipo del campo
     * @return il resource type AEM corrispondente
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
                LOG.warn("Unknown field type: {}, defaulting to text", type);
                return "myNMsite/components/form/text";
        }
    }

    /**
     * Invia una risposta di errore
     */
    private void sendErrorResponse(SlingHttpServletResponse response, String message) throws IOException {
        JsonObject errorResponse = new JsonObject();
        errorResponse.addProperty("status", "error");
        errorResponse.addProperty("message", message);

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setStatus(SlingHttpServletResponse.SC_BAD_REQUEST);
        response.getWriter().write(errorResponse.toString());
    }
}
