package net.nicolamurtas.formservice.controller;

import net.nicolamurtas.formservice.model.FormDefinition;
import net.nicolamurtas.formservice.model.FormValidationRequest;
import net.nicolamurtas.formservice.model.FormValidationResponse;
import net.nicolamurtas.formservice.repository.FormRepository;
import net.nicolamurtas.formservice.service.FormValidationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST Controller for form operations.
 */
@RestController
@RequestMapping("/api/form")
public class FormController {

    private final FormRepository formRepository;
    private final FormValidationService validationService;

    public FormController(FormRepository formRepository, FormValidationService validationService) {
        this.formRepository = formRepository;
        this.validationService = validationService;
    }

    /**
     * GET /api/form/{formName}
     * Returns the complete form definition including all field details.
     */
    @GetMapping("/{formName}")
    public ResponseEntity<FormDefinition> getFormDefinition(@PathVariable String formName) {
        return formRepository.findByName(formName)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/form/{formName}/fields
     * Returns only the field names of the form.
     */
    @GetMapping("/{formName}/fields")
    public ResponseEntity<Map<String, Object>> getFormFieldNames(@PathVariable String formName) {
        return formRepository.findByName(formName)
            .map(formDef -> {
                List<String> fieldNames = formDef.getFields().stream()
                    .map(net.nicolamurtas.formservice.model.FormField::getName)
                    .collect(Collectors.toList());

                Map<String, Object> response = Map.of(
                    "formName", formName,
                    "fields", fieldNames
                );

                return ResponseEntity.ok(response);
            })
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/form/validate
     * Validates form data against the form definition.
     * Checks required fields and validates data types/formats.
     */
    @PostMapping("/validate")
    public ResponseEntity<FormValidationResponse> validateForm(@RequestBody FormValidationRequest request) {
        if (request.getFormName() == null || request.getFormName().trim().isEmpty()) {
            FormValidationResponse errorResponse = FormValidationResponse.builder()
                .valid(false)
                .message("Form name is required")
                .errors(Map.of("formName", List.of("Form name cannot be empty")))
                .build();
            return ResponseEntity.badRequest().body(errorResponse);
        }

        FormValidationResponse response = validationService.validate(request);

        if (response.isValid()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
        }
    }

    /**
     * GET /api/form
     * Returns list of all available forms.
     */
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllForms() {
        List<String> formNames = formRepository.getAllFormNames();
        Map<String, Object> response = Map.of(
            "forms", formNames,
            "count", formNames.size()
        );
        return ResponseEntity.ok(response);
    }
}
