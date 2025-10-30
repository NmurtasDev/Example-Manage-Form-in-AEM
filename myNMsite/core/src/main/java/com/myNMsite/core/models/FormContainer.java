package com.myNMsite.core.models;

import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.models.annotations.DefaultInjectionStrategy;
import org.apache.sling.models.annotations.Model;
import org.apache.sling.models.annotations.injectorspecific.ValueMapValue;
import org.apache.sling.models.annotations.injectorspecific.SlingObject;

import javax.annotation.PostConstruct;

/**
 * Sling Model for Form Container component.
 * Provides properties for rendering the form and handling submission.
 */
@Model(
    adaptables = {SlingHttpServletRequest.class, Resource.class},
    defaultInjectionStrategy = DefaultInjectionStrategy.OPTIONAL
)
public class FormContainer {

    @ValueMapValue
    private String formName;

    @ValueMapValue
    private Boolean autoPopulate;

    @ValueMapValue
    private String formSchema;

    @ValueMapValue
    private String formTitle;

    @ValueMapValue
    private String formDescription;

    @ValueMapValue
    private String actionType;

    @ValueMapValue
    private String redirect;

    @SlingObject
    private Resource resource;

    private String action;

    @PostConstruct
    protected void init() {
        // Set form action to submission servlet
        this.action = resource.getPath() + ".submit.html";

        // Default redirect to current page with success parameter
        if (redirect == null || redirect.isEmpty()) {
            this.redirect = resource.getPath() + ".html?success=true";
        }
    }

    public String getFormName() {
        return formName;
    }

    public Boolean getAutoPopulate() {
        return autoPopulate != null ? autoPopulate : false;
    }

    public String getFormSchemaJson() {
        return formSchema;
    }

    public String getFormTitle() {
        return formTitle;
    }

    public String getFormDescription() {
        return formDescription;
    }

    public String getActionType() {
        return actionType != null ? actionType : "validation";
    }

    public String getRedirect() {
        return redirect;
    }

    public String getAction() {
        return action;
    }

    public String getResourcePath() {
        return resource.getPath();
    }
}
