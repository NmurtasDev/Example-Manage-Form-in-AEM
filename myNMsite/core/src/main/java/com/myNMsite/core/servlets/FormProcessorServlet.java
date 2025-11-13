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

import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.SlingAllMethodsServlet;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.propertytypes.ServiceDescription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import java.io.IOException;
import java.util.Enumeration;

import com.google.gson.JsonObject;

/**
 * Servlet per processare le submission delle form generate
 * Path: /bin/myNMsite/formprocessor
 */
@Component(
    service = Servlet.class,
    property = {
        "sling.servlet.paths=/bin/myNMsite/formprocessor",
        "sling.servlet.methods=[POST,GET]"
    }
)
@ServiceDescription("Form Processor Servlet - Gestisce le submission delle form dinamiche")
public class FormProcessorServlet extends SlingAllMethodsServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = LoggerFactory.getLogger(FormProcessorServlet.class);

    @Override
    protected void doPost(final SlingHttpServletRequest request,
                         final SlingHttpServletResponse response) throws ServletException, IOException {

        LOG.info("FormProcessorServlet - Processing form submission");

        try {
            // Estrai i parametri della form
            JsonObject formData = new JsonObject();
            Enumeration<String> parameterNames = request.getParameterNames();

            while (parameterNames.hasMoreElements()) {
                String paramName = parameterNames.nextElement();
                String paramValue = request.getParameter(paramName);
                formData.addProperty(paramName, paramValue);
                LOG.debug("Form parameter: {} = {}", paramName, paramValue);
            }

            // Simula una chiamata al backend
            // In produzione, qui faresti una chiamata REST a un servizio esterno
            JsonObject backendResponse = callBackendService(formData);

            // Ritorna la risposta
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.setStatus(SlingHttpServletResponse.SC_OK);
            response.getWriter().write(backendResponse.toString());

            LOG.info("FormProcessorServlet - Form processed successfully");

        } catch (Exception e) {
            LOG.error("Error processing form submission", e);

            JsonObject errorResponse = new JsonObject();
            errorResponse.addProperty("status", "error");
            errorResponse.addProperty("message", e.getMessage());

            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.setStatus(SlingHttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(errorResponse.toString());
        }
    }

    @Override
    protected void doGet(final SlingHttpServletRequest request,
                        final SlingHttpServletResponse response) throws ServletException, IOException {

        JsonObject info = new JsonObject();
        info.addProperty("servlet", "FormProcessorServlet");
        info.addProperty("description", "POST form data to this endpoint to process forms");
        info.addProperty("path", "/bin/myNMsite/formprocessor");

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(info.toString());
    }

    /**
     * Simula una chiamata a un backend service
     * In produzione, qui implementeresti la logica per chiamare un servizio esterno
     *
     * @param formData i dati della form
     * @return la risposta del backend
     */
    private JsonObject callBackendService(JsonObject formData) {
        LOG.debug("Calling backend service with data: {}", formData);

        // Simulazione di processing
        JsonObject response = new JsonObject();
        response.addProperty("status", "success");
        response.addProperty("message", "Form submitted successfully");
        response.add("receivedData", formData);
        response.addProperty("timestamp", System.currentTimeMillis());

        return response;
    }
}
