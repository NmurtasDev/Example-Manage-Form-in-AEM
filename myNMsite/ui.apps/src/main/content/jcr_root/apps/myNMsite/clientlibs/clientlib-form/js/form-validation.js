/**
 * Form Field Validation
 * Client-side validation for form fields
 */
(function() {
    'use strict';

    const SELECTORS = {
        FORM_CONTAINER: '[data-cmp-hook-form="container"]',
        FIELD: '[data-cmp-hook-form-field]',
        ERROR_CONTAINER: '.cmp-form-field__error',
        ERROR_TEXT: '.cmp-form-field__error-text'
    };

    /**
     * Validate a single field
     */
    function validateField(field) {
        const input = field.querySelector('input, select, textarea');
        if (!input) return true;

        const errors = [];
        const value = input.value.trim();
        const isRequired = input.dataset.cmpRequired === 'true';
        const fieldLabel = field.querySelector('.cmp-form-field__label')?.textContent.trim() || 'This field';

        // Required validation
        if (isRequired && !value) {
            errors.push(fieldLabel + ' is required');
        }

        if (value) {
            // Email validation
            if (input.type === 'email') {
                const emailRegex = /^[a-zA-Z0-9._-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;
                if (!emailRegex.test(value)) {
                    errors.push('Please enter a valid email address');
                }
            }

            // Number validation
            if (input.type === 'number') {
                const numValue = parseFloat(value);
                const min = input.dataset.cmpMin ? parseFloat(input.dataset.cmpMin) : null;
                const max = input.dataset.cmpMax ? parseFloat(input.dataset.cmpMax) : null;

                if (min !== null && numValue < min) {
                    errors.push(fieldLabel + ' must be at least ' + min);
                }
                if (max !== null && numValue > max) {
                    errors.push(fieldLabel + ' must be at most ' + max);
                }
            }

            // Text length validation
            if (input.tagName === 'INPUT' || input.tagName === 'TEXTAREA') {
                const minLength = input.dataset.cmpMinLength ? parseInt(input.dataset.cmpMinLength) : null;
                const maxLength = input.dataset.cmpMaxLength ? parseInt(input.dataset.cmpMaxLength) : null;

                if (minLength !== null && value.length < minLength) {
                    errors.push(fieldLabel + ' must be at least ' + minLength + ' characters');
                }
                if (maxLength !== null && value.length > maxLength) {
                    errors.push(fieldLabel + ' must be at most ' + maxLength + ' characters');
                }
            }

            // Pattern validation
            const pattern = input.dataset.cmpPattern;
            if (pattern) {
                const regex = new RegExp(pattern);
                if (!regex.test(value)) {
                    errors.push(fieldLabel + ' format is invalid');
                }
            }
        }

        // Radio button validation
        if (input.type === 'radio' && isRequired) {
            const radioGroup = field.querySelectorAll('input[type="radio"][name="' + input.name + '"]');
            const isChecked = Array.from(radioGroup).some(radio => radio.checked);
            if (!isChecked) {
                errors.push(fieldLabel + ' is required');
            }
        }

        // Display errors
        const errorContainer = field.querySelector(SELECTORS.ERROR_CONTAINER);
        const errorText = field.querySelector(SELECTORS.ERROR_TEXT);

        if (errors.length > 0) {
            if (errorContainer && errorText) {
                errorText.textContent = errors.join('. ');
                errorContainer.style.display = 'block';
            }
            input.setAttribute('aria-invalid', 'true');
            return false;
        } else {
            if (errorContainer) {
                errorContainer.style.display = 'none';
            }
            input.removeAttribute('aria-invalid');
            return true;
        }
    }

    /**
     * Validate all fields in form
     */
    function validateForm(form) {
        const fields = form.querySelectorAll(SELECTORS.FIELD);
        let isValid = true;

        fields.forEach(function(field) {
            if (!validateField(field)) {
                isValid = false;
            }
        });

        return isValid;
    }

    /**
     * Initialize validation on form
     */
    function initFormValidation(form) {
        const fields = form.querySelectorAll(SELECTORS.FIELD);

        // Add blur validation to each field
        fields.forEach(function(field) {
            const inputs = field.querySelectorAll('input, select, textarea');
            inputs.forEach(function(input) {
                input.addEventListener('blur', function() {
                    validateField(field);
                });

                // Clear error on input
                input.addEventListener('input', function() {
                    const errorContainer = field.querySelector(SELECTORS.ERROR_CONTAINER);
                    if (errorContainer) {
                        errorContainer.style.display = 'none';
                    }
                });
            });
        });

        // Store validation function on form
        form.validateForm = function() {
            return validateForm(form);
        };
    }

    /**
     * Initialize on page load
     */
    function init() {
        const formContainers = document.querySelectorAll(SELECTORS.FORM_CONTAINER);
        formContainers.forEach(initFormValidation);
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
