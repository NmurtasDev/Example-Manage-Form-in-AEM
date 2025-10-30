package net.nicolamurtas.formservice.repository;

import net.nicolamurtas.formservice.model.FieldType;
import net.nicolamurtas.formservice.model.FormDefinition;
import net.nicolamurtas.formservice.model.FormField;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Repository for managing form definitions.
 * In a real application, this would connect to a database.
 */
@Repository
public class FormRepository {

    private final Map<String, FormDefinition> forms = new HashMap<>();

    public FormRepository() {
        initializeForms();
    }

    /**
     * Initialize with sample forms.
     */
    private void initializeForms() {
        // Registration Form
        FormDefinition registrationForm = FormDefinition.builder()
            .formName("registration")
            .title("User Registration Form")
            .description("Complete this form to create a new account")
            .fields(List.of(
                FormField.builder()
                    .name("fullName")
                    .label("Full Name")
                    .type(FieldType.TEXT)
                    .required(true)
                    .placeholder("Enter your full name")
                    .minLength(3)
                    .maxLength(100)
                    .helpText("Please enter your first and last name")
                    .build(),

                FormField.builder()
                    .name("email")
                    .label("Email Address")
                    .type(FieldType.EMAIL)
                    .required(true)
                    .placeholder("your.email@example.com")
                    .pattern("^[A-Za-z0-9+_.-]+@(.+)$")
                    .helpText("We'll never share your email with anyone")
                    .build(),

                FormField.builder()
                    .name("age")
                    .label("Age")
                    .type(FieldType.NUMBER)
                    .required(true)
                    .min(18)
                    .max(120)
                    .placeholder("Enter your age")
                    .helpText("You must be at least 18 years old")
                    .build(),

                FormField.builder()
                    .name("country")
                    .label("Country")
                    .type(FieldType.SELECT)
                    .required(true)
                    .options(List.of(
                        FormField.Option.builder().value("").label("Select a country").build(),
                        FormField.Option.builder().value("IT").label("Italy").build(),
                        FormField.Option.builder().value("US").label("United States").build(),
                        FormField.Option.builder().value("UK").label("United Kingdom").build(),
                        FormField.Option.builder().value("FR").label("France").build(),
                        FormField.Option.builder().value("DE").label("Germany").build()
                    ))
                    .helpText("Select your country of residence")
                    .build(),

                FormField.builder()
                    .name("gender")
                    .label("Gender")
                    .type(FieldType.RADIO_GROUP)
                    .required(false)
                    .options(List.of(
                        FormField.Option.builder().value("male").label("Male").build(),
                        FormField.Option.builder().value("female").label("Female").build(),
                        FormField.Option.builder().value("other").label("Other").build(),
                        FormField.Option.builder().value("prefer-not-to-say").label("Prefer not to say").build()
                    ))
                    .build(),

                FormField.builder()
                    .name("interests")
                    .label("Interests")
                    .type(FieldType.SELECT)
                    .required(false)
                    .options(List.of(
                        FormField.Option.builder().value("tech").label("Technology").build(),
                        FormField.Option.builder().value("sports").label("Sports").build(),
                        FormField.Option.builder().value("music").label("Music").build(),
                        FormField.Option.builder().value("art").label("Art").build(),
                        FormField.Option.builder().value("travel").label("Travel").build()
                    ))
                    .helpText("Select your primary interest (optional)")
                    .build()
            ))
            .build();

        // Contact Form
        FormDefinition contactForm = FormDefinition.builder()
            .formName("contact")
            .title("Contact Us")
            .description("Send us a message and we'll get back to you")
            .fields(List.of(
                FormField.builder()
                    .name("name")
                    .label("Your Name")
                    .type(FieldType.TEXT)
                    .required(true)
                    .minLength(2)
                    .maxLength(50)
                    .build(),

                FormField.builder()
                    .name("email")
                    .label("Email")
                    .type(FieldType.EMAIL)
                    .required(true)
                    .pattern("^[A-Za-z0-9+_.-]+@(.+)$")
                    .build(),

                FormField.builder()
                    .name("subject")
                    .label("Subject")
                    .type(FieldType.SELECT)
                    .required(true)
                    .options(List.of(
                        FormField.Option.builder().value("").label("Select a subject").build(),
                        FormField.Option.builder().value("general").label("General Inquiry").build(),
                        FormField.Option.builder().value("support").label("Technical Support").build(),
                        FormField.Option.builder().value("sales").label("Sales").build(),
                        FormField.Option.builder().value("feedback").label("Feedback").build()
                    ))
                    .build(),

                FormField.builder()
                    .name("message")
                    .label("Message")
                    .type(FieldType.TEXTAREA)
                    .required(true)
                    .minLength(10)
                    .maxLength(1000)
                    .placeholder("Enter your message here...")
                    .build(),

                FormField.builder()
                    .name("priority")
                    .label("Priority")
                    .type(FieldType.RADIO_GROUP)
                    .required(true)
                    .options(List.of(
                        FormField.Option.builder().value("low").label("Low").build(),
                        FormField.Option.builder().value("medium").label("Medium").selected(true).build(),
                        FormField.Option.builder().value("high").label("High").build(),
                        FormField.Option.builder().value("urgent").label("Urgent").build()
                    ))
                    .build()
            ))
            .build();

        forms.put("registration", registrationForm);
        forms.put("contact", contactForm);
    }

    /**
     * Find form definition by name.
     */
    public Optional<FormDefinition> findByName(String formName) {
        return Optional.ofNullable(forms.get(formName));
    }

    /**
     * Get all form names.
     */
    public List<String> getAllFormNames() {
        return List.copyOf(forms.keySet());
    }
}
