package com.myNMsite.core.services;

import com.myNMsite.core.models.FormSchema;

import java.util.Optional;

/**
 * Service interface for fetching form schemas from external Form Service.
 */
public interface FormSchemaService {

    /**
     * Fetch form schema by name from the Form Service.
     *
     * @param formName Name of the form
     * @return Optional containing the FormSchema if found
     */
    Optional<FormSchema> getFormSchema(String formName);

    /**
     * Check if the Form Service is reachable.
     *
     * @return true if service is available
     */
    boolean isServiceAvailable();
}
