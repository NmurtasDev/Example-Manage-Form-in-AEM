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
package com.myNMsite.core.models;

import javax.annotation.PostConstruct;
import javax.inject.Inject;

import org.apache.sling.api.resource.Resource;
import org.apache.sling.models.annotations.Default;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.InjectionStrategy;
import org.apache.sling.models.annotations.injectorspecific.SlingObject;
import org.apache.sling.models.annotations.injectorspecific.ValueMapValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

/**
 * Sling Model per il componente Form Generator
 * Gestisce la configurazione della form e il processing del codice form
 */
@Model(adaptables = Resource.class)
public class FormGeneratorModel {

    private static final Logger LOG = LoggerFactory.getLogger(FormGeneratorModel.class);

    @ValueMapValue(injectionStrategy = InjectionStrategy.OPTIONAL)
    @Default(values = "")
    private String formCode;

    @ValueMapValue(injectionStrategy = InjectionStrategy.OPTIONAL)
    @Default(values = "")
    private String formId;

    @ValueMapValue(injectionStrategy = InjectionStrategy.OPTIONAL)
    @Default(values = "/bin/myNMsite/formprocessor")
    private String backendUrl;

    @ValueMapValue(injectionStrategy = InjectionStrategy.OPTIONAL)
    @Default(booleanValues = true)
    private boolean autoGenerate;

    @SlingObject
    private Resource currentResource;

    private boolean hasFormCode;
    private String actionUrl;

    @PostConstruct
    protected void init() {
        hasFormCode = formCode != null && !formCode.trim().isEmpty();

        // Imposta l'URL di azione per il form
        if (formId != null && !formId.isEmpty()) {
            actionUrl = backendUrl + "/" + formId;
        } else {
            actionUrl = backendUrl;
        }

        if (hasFormCode) {
            LOG.debug("Form Generator initialized with formId: {} and formCode length: {}",
                     formId, formCode.length());

            // Valida il codice form (JSON o XML)
            if (isValidJson(formCode)) {
                LOG.debug("Form code is valid JSON");
            } else if (isValidXml(formCode)) {
                LOG.debug("Form code is valid XML");
            } else {
                LOG.warn("Form code is neither valid JSON nor XML for formId: {}", formId);
            }
        }
    }

    /**
     * @return il codice della form configurato
     */
    public String getFormCode() {
        return formCode;
    }

    /**
     * @return l'ID univoco della form
     */
    public String getFormId() {
        return formId;
    }

    /**
     * @return l'URL del backend per il processing
     */
    public String getBackendUrl() {
        return backendUrl;
    }

    /**
     * @return true se la generazione automatica è abilitata
     */
    public boolean isAutoGenerate() {
        return autoGenerate;
    }

    /**
     * @return true se il codice form è stato configurato
     */
    public boolean hasFormCode() {
        return hasFormCode;
    }

    /**
     * @return l'URL di azione per il form
     */
    public String getActionUrl() {
        return actionUrl;
    }

    /**
     * @return il path della risorsa corrente
     */
    public String getResourcePath() {
        return currentResource != null ? currentResource.getPath() : "";
    }

    /**
     * Valida se una stringa è un JSON valido
     */
    private boolean isValidJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            return false;
        }
        try {
            new Gson().fromJson(json, Object.class);
            return true;
        } catch (JsonSyntaxException e) {
            return false;
        }
    }

    /**
     * Valida se una stringa è un XML valido (basic check)
     */
    private boolean isValidXml(String xml) {
        if (xml == null || xml.trim().isEmpty()) {
            return false;
        }
        String trimmed = xml.trim();
        return trimmed.startsWith("<") && trimmed.endsWith(">");
    }
}
