/**
 * Form Submission Handler
 * Handles AJAX form submission with validation
 */
(function() {
    'use strict';

    const SELECTORS = {
        FORM_CONTAINER: '[data-cmp-hook-form="container"]',
        FORM_CONTENT: '.cmp-form__content',
        SUCCESS_MESSAGE: '.cmp-form__message--success',
        ERROR_MESSAGE: '.cmp-form__message--error'
    };

    /**
     * Show success message
     */
    function showSuccessMessage(container, message) {
        const successMsg = container.querySelector(SELECTORS.SUCCESS_MESSAGE);
        const errorMsg = container.querySelector(SELECTORS.ERROR_MESSAGE);

        if (errorMsg) {
            errorMsg.style.display = 'none';
        }

        if (successMsg) {
            const messageText = successMsg.querySelector('p');
            if (messageText && message) {
                messageText.textContent = message;
            }
            successMsg.style.display = 'block';

            // Scroll to success message
            successMsg.scrollIntoView({ behavior: 'smooth', block: 'center' });
        }
    }

    /**
     * Show error message
     */
    function showErrorMessage(container, message) {
        const successMsg = container.querySelector(SELECTORS.SUCCESS_MESSAGE);
        const errorMsg = container.querySelector(SELECTORS.ERROR_MESSAGE);

        if (successMsg) {
            successMsg.style.display = 'none';
        }

        if (errorMsg) {
            const messageText = errorMsg.querySelector('p');
            if (messageText && message) {
                messageText.textContent = message;
            }
            errorMsg.style.display = 'block';

            // Scroll to error message
            errorMsg.scrollIntoView({ behavior: 'smooth', block: 'center' });
        }
    }

    /**
     * Handle form submission
     */
    function handleSubmit(event) {
        event.preventDefault();

        const form = event.target;
        const container = form.closest(SELECTORS.FORM_CONTAINER);

        // Validate form
        if (typeof form.validateForm === 'function') {
            if (!form.validateForm()) {
                showErrorMessage(container, 'Please correct the errors in the form');
                return;
            }
        }

        // Prepare form data
        const formData = new FormData(form);

        // Submit via AJAX
        fetch(form.action, {
            method: 'POST',
            body: formData,
            headers: {
                'Accept': 'application/json'
            }
        })
        .then(function(response) {
            return response.json().then(function(data) {
                return { status: response.status, data: data };
            });
        })
        .then(function(result) {
            if (result.status === 200 && result.data.success) {
                // Success
                showSuccessMessage(container, result.data.message || 'Form submitted successfully!');
                form.reset();

                // Redirect if specified
                const redirectUrl = formData.get(':redirect');
                if (redirectUrl && !redirectUrl.includes('success=true')) {
                    setTimeout(function() {
                        window.location.href = redirectUrl;
                    }, 2000);
                }
            } else {
                // Validation or other errors
                let errorMessage = 'An error occurred while submitting the form.';

                if (result.data.validationErrors && result.data.validationErrors.length > 0) {
                    errorMessage = result.data.validationErrors.join('. ');
                } else if (result.data.error) {
                    errorMessage = result.data.error;
                }

                showErrorMessage(container, errorMessage);
            }
        })
        .catch(function(error) {
            console.error('Form submission error:', error);
            showErrorMessage(container, 'A network error occurred. Please try again.');
        });
    }

    /**
     * Initialize form submission handler
     */
    function initFormSubmission(container) {
        const form = container.querySelector(SELECTORS.FORM_CONTENT);
        if (form) {
            form.addEventListener('submit', handleSubmit);
        }
    }

    /**
     * Initialize on page load
     */
    function init() {
        const formContainers = document.querySelectorAll(SELECTORS.FORM_CONTAINER);
        formContainers.forEach(initFormSubmission);
    }

    // Initialize when DOM is ready
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }

    // Re-initialize on Granite UI events (AEM author mode)
    if (window.Granite && window.Granite.author) {
        document.addEventListener('cq-contentframe-ready', init);
    }

})();
