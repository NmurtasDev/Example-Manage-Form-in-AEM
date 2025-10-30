# Form Service - Spring Boot Microservice

Un microservizio Spring Boot per la gestione e validazione di form con **Mutual TLS Authentication**.

## Caratteristiche

- ✅ **Mutual TLS (mTLS)**: Autenticazione bidirezionale server-client
- ✅ **3 Endpoint REST**:
  - `GET /api/form/{formName}` - Restituisce definizione completa del form
  - `GET /api/form/{formName}/fields` - Restituisce solo i nomi dei campi
  - `POST /api/form/validate` - Valida i dati del form
- ✅ **Campi Complessi**: Select, Radio Group, Text, Email, Number, Textarea
- ✅ **Validazione Avanzata**: Required fields, min/max length, pattern matching
- ✅ **Form Predefiniti**: Registration e Contact form

## Requisiti

- Java 21+
- Maven 3.8+
- keytool (incluso in JDK)

## Struttura del Progetto

```
form-service/
├── src/
│   ├── main/
│   │   ├── java/net/nicolamurtas/formservice/
│   │   │   ├── FormServiceApplication.java      # Main class
│   │   │   ├── config/
│   │   │   │   └── SecurityConfig.java          # Mutual TLS configuration
│   │   │   ├── controller/
│   │   │   │   └── FormController.java          # REST endpoints
│   │   │   ├── model/
│   │   │   │   ├── FieldType.java
│   │   │   │   ├── FormField.java
│   │   │   │   ├── FormDefinition.java
│   │   │   │   ├── FormValidationRequest.java
│   │   │   │   └── FormValidationResponse.java
│   │   │   ├── repository/
│   │   │   │   └── FormRepository.java          # In-memory form storage
│   │   │   └── service/
│   │   │       └── FormValidationService.java   # Validation logic
│   │   └── resources/
│   │       ├── application.yml                  # Configuration
│   │       └── keystore/                        # SSL certificates
│   └── test/
├── pom.xml
├── generate-certs.sh                            # Certificate generation script
└── README.md
```

## Quick Start

### 1. Generare i Certificati SSL

```bash
cd form-service
./generate-certs.sh
```

Questo script genera:
- `server-keystore.p12` - Certificato server
- `server-truststore.p12` - Truststore server (contiene cert client)
- `client-keystore.p12` - Certificato client
- `client-truststore.p12` - Truststore client (contiene cert server)

Password per tutti i keystore: **changeit**

### 2. Compilare il Progetto

```bash
mvn clean package
```

### 3. Avviare il Microservizio

```bash
mvn spring-boot:run
```

oppure:

```bash
java -jar target/form-service-1.0.0.jar
```

Il servizio sarà disponibile su: `https://localhost:8443`

## API Endpoints

### 1. GET /api/form/{formName}

Restituisce la definizione completa del form con tutti i dettagli dei campi.

**Esempio:**

```bash
curl -k --cert src/main/resources/keystore/client-cert.pem \
     --key src/main/resources/keystore/client-key.pem \
     https://localhost:8443/api/form/registration
```

**Response:**

```json
{
  "formName": "registration",
  "title": "User Registration Form",
  "description": "Complete this form to create a new account",
  "fields": [
    {
      "name": "fullName",
      "label": "Full Name",
      "type": "TEXT",
      "required": true,
      "placeholder": "Enter your full name",
      "minLength": 3,
      "maxLength": 100,
      "helpText": "Please enter your first and last name"
    },
    {
      "name": "email",
      "label": "Email Address",
      "type": "EMAIL",
      "required": true,
      "placeholder": "your.email@example.com",
      "pattern": "^[A-Za-z0-9+_.-]+@(.+)$"
    },
    {
      "name": "country",
      "label": "Country",
      "type": "SELECT",
      "required": true,
      "options": [
        {"value": "", "label": "Select a country"},
        {"value": "IT", "label": "Italy"},
        {"value": "US", "label": "United States"},
        {"value": "UK", "label": "United Kingdom"}
      ]
    },
    {
      "name": "gender",
      "label": "Gender",
      "type": "RADIO_GROUP",
      "required": false,
      "options": [
        {"value": "male", "label": "Male"},
        {"value": "female", "label": "Female"},
        {"value": "other", "label": "Other"}
      ]
    }
  ]
}
```

### 2. GET /api/form/{formName}/fields

Restituisce solo i nomi dei campi del form.

**Esempio:**

```bash
curl -k --cert src/main/resources/keystore/client-cert.pem \
     --key src/main/resources/keystore/client-key.pem \
     https://localhost:8443/api/form/registration/fields
```

**Response:**

```json
{
  "formName": "registration",
  "fields": [
    "fullName",
    "email",
    "age",
    "country",
    "gender",
    "interests"
  ]
}
```

### 3. POST /api/form/validate

Valida i dati del form contro la definizione, verificando campi obbligatori e regole di validazione.

**Esempio:**

```bash
curl -k --cert src/main/resources/keystore/client-cert.pem \
     --key src/main/resources/keystore/client-key.pem \
     -X POST https://localhost:8443/api/form/validate \
     -H "Content-Type: application/json" \
     -d '{
       "formName": "registration",
       "formData": {
         "fullName": "Mario Rossi",
         "email": "mario.rossi@example.com",
         "age": 25,
         "country": "IT"
       }
     }'
```

**Response (Valid):**

```json
{
  "valid": true,
  "message": "Form is valid",
  "errors": {}
}
```

**Response (Invalid):**

```json
{
  "valid": false,
  "message": "Form contains errors",
  "errors": {
    "fullName": ["Full Name is required"],
    "email": ["Email Address must be a valid email address"],
    "age": ["Age must be at least 18"]
  }
}
```

### 4. GET /api/form

Restituisce la lista di tutti i form disponibili.

**Esempio:**

```bash
curl -k --cert src/main/resources/keystore/client-cert.pem \
     --key src/main/resources/keystore/client-key.pem \
     https://localhost:8443/api/form
```

**Response:**

```json
{
  "forms": ["registration", "contact"],
  "count": 2
}
```

## Form Disponibili

### 1. Registration Form (`registration`)

Campi:
- **fullName** (TEXT, required): Nome completo (min 3, max 100 caratteri)
- **email** (EMAIL, required): Email valida
- **age** (NUMBER, required): Età (min 18, max 120)
- **country** (SELECT, required): Paese (IT, US, UK, FR, DE)
- **gender** (RADIO_GROUP, optional): Genere
- **interests** (SELECT, optional): Interessi

### 2. Contact Form (`contact`)

Campi:
- **name** (TEXT, required): Nome (min 2, max 50 caratteri)
- **email** (EMAIL, required): Email valida
- **subject** (SELECT, required): Oggetto (general, support, sales, feedback)
- **message** (TEXTAREA, required): Messaggio (min 10, max 1000 caratteri)
- **priority** (RADIO_GROUP, required): Priorità (low, medium, high, urgent)

## Regole di Validazione

Il servizio valida automaticamente:

✅ **Required Fields**: Campi obbligatori devono essere presenti e non vuoti
✅ **Min/Max Length**: Lunghezza minima e massima per campi di testo
✅ **Pattern Matching**: Validazione regex (es. email)
✅ **Numeric Range**: Min/max per campi numerici
✅ **Option Validation**: Valori selezionati devono essere nelle opzioni disponibili

## Testing con curl

### Esportare i certificati in formato PEM

Per usare curl, devi prima esportare i certificati in formato PEM:

```bash
# Client certificate
openssl pkcs12 -in src/main/resources/keystore/client-keystore.p12 \
    -out src/main/resources/keystore/client-cert.pem \
    -clcerts -nokeys -password pass:changeit

# Client key
openssl pkcs12 -in src/main/resources/keystore/client-keystore.p12 \
    -out src/main/resources/keystore/client-key.pem \
    -nocerts -nodes -password pass:changeit
```

### Esempi di Test

**Test validazione con dati corretti:**

```bash
curl -k --cert src/main/resources/keystore/client-cert.pem \
     --key src/main/resources/keystore/client-key.pem \
     -X POST https://localhost:8443/api/form/validate \
     -H "Content-Type: application/json" \
     -d '{
       "formName": "contact",
       "formData": {
         "name": "Mario Rossi",
         "email": "mario@example.com",
         "subject": "support",
         "message": "Ciao, ho bisogno di aiuto con il servizio",
         "priority": "medium"
       }
     }'
```

**Test validazione con dati mancanti:**

```bash
curl -k --cert src/main/resources/keystore/client-cert.pem \
     --key src/main/resources/keystore/client-key.pem \
     -X POST https://localhost:8443/api/form/validate \
     -H "Content-Type: application/json" \
     -d '{
       "formName": "registration",
       "formData": {
         "fullName": "AB",
         "age": 15
       }
     }'
```

## Testing con Postman

1. Importa i certificati client:
   - Settings → Certificates → Add Certificate
   - Host: `localhost:8443`
   - CRT file: `client-cert.pem`
   - KEY file: `client-key.pem`

2. Disabilita SSL verification (solo per development):
   - Settings → General → SSL certificate verification → OFF

3. Fai le richieste agli endpoint

## Mutual TLS - Come Funziona

1. **Client** invia richiesta HTTPS con il proprio certificato
2. **Server** verifica il certificato client contro il truststore
3. **Client** verifica il certificato server contro il suo truststore
4. Solo se entrambi i certificati sono validi, la connessione viene stabilita
5. **Spring Security** estrae il CN dal certificato client e lo usa come username

## Configurazione

Modifica `src/main/resources/application.yml` per cambiare:

- Porta del server
- Password dei keystore
- Path ai certificati
- Livello di log

## Aggiungere Nuovi Form

Modifica `FormRepository.java` nel metodo `initializeForms()`:

```java
FormDefinition myForm = FormDefinition.builder()
    .formName("myForm")
    .title("My Custom Form")
    .fields(List.of(
        FormField.builder()
            .name("myField")
            .label("My Field")
            .type(FieldType.TEXT)
            .required(true)
            .build()
    ))
    .build();

forms.put("myForm", myForm);
```

## Sicurezza in Produzione

⚠️ **IMPORTANTE**: Questa configurazione è per development!

Per produzione:
1. Usa certificati firmati da CA reale (non self-signed)
2. Implementa rotazione dei certificati
3. Verifica il CN del client contro database/whitelist
4. Abilita CSRF protection
5. Usa password complesse per keystore
6. Non includere keystore nel repository (usa secrets management)

## Troubleshooting

### Errore: "unable to find valid certification path"

Il client non si fida del certificato server. Assicurati di usare il client-truststore corretto.

### Errore: "Received fatal alert: bad_certificate"

Il server non accetta il certificato client. Verifica che:
- Il certificato client sia nel server-truststore
- Il certificato client non sia scaduto
- Il formato del certificato sia corretto

### Errore: "Connection refused"

Il servizio non è in esecuzione. Avvia con `mvn spring-boot:run`

## Author

**Nicola Murtas**
- Email: portfolio@nicolamurtas.net
- GitHub: [@NmurtasDev](https://github.com/NmurtasDev)

## License

MIT License
