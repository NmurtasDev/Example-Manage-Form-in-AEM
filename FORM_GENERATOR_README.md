# AEM Dynamic Form Generator

Sistema per la generazione dinamica di form in AEM Cloud basato su codice JSON.

## Architettura

### Flusso di Lavoro

1. **Dialog Padre** - L'autore apre la dialog del componente Form Generator
2. **Inserimento Codice** - Inserisce il codice JSON della form nella dialog
3. **Salvataggio** - Al salvataggio, il componente memorizza la configurazione
4. **Postprocess** - Il listener intercetta il salvataggio e genera automaticamente i componenti form
5. **Componenti Editabili** - I componenti generati hanno dialog proprie e possono essere editati manualmente

## Componenti Creati

### 1. Form Generator (`/apps/myNMsite/components/formgenerator`)

Componente principale che gestisce la configurazione della form dinamica.

**Dialog Properties:**
- `formCode` (textarea) - Codice JSON della form da generare
- `formId` (textfield) - ID univoco della form
- `backendUrl` (textfield) - URL del backend per il processing (default: `/bin/myNMsite/formprocessor`)
- `autoGenerate` (checkbox) - Abilita la generazione automatica al salvataggio

**Sling Model:** `FormGeneratorModel.java`

### 2. Componenti Form con Dialog Custom

Tutti i componenti form ora hanno dialog editabili:

#### Form Text (`/apps/myNMsite/components/form/text`)
- Nome elemento
- Titolo
- Valore predefinito
- Messaggio di aiuto
- Tipo (text, email, tel, number, password, textarea, date)
- Required
- Read-only

#### Form Button (`/apps/myNMsite/components/form/button`)
- Nome elemento
- Titolo
- Tipo (button, submit, reset)
- Valore

#### Form Options (`/apps/myNMsite/components/form/options`)
- Nome elemento
- Titolo
- Tipo (checkbox, radio, dropdown, multi-dropdown)
- Messaggio di aiuto
- Items (multifield con text, value, selected)

#### Form Hidden (`/apps/myNMsite/components/form/hidden`)
- Nome elemento
- Valore

## Backend Services

### 1. FormGeneratorServlet (`/bin/myNMsite/formgenerator`)

Servlet POST per generare manualmente i componenti form.

**Parametri:**
- `formCode` - Codice JSON della form
- `resourcePath` - Path della risorsa Form Generator

**Response:**
```json
{
  "status": "success",
  "message": "Form components generated successfully",
  "componentsCreated": 3
}
```

### 2. FormProcessorServlet (`/bin/myNMsite/formprocessor`)

Servlet per processare le submission delle form generate.

**Methods:** POST, GET

**Response (POST):**
```json
{
  "status": "success",
  "message": "Form submitted successfully",
  "receivedData": { ... },
  "timestamp": 1234567890
}
```

### 3. FormGeneratorListener

Listener JCR che intercetta automaticamente i salvataggi del componente Form Generator e genera i componenti quando `autoGenerate` è abilitato.

**Eventi:** ADDED, CHANGED su `/content`

## Formato JSON della Form

### Esempio Base

```json
{
  "fields": [
    {
      "type": "text",
      "name": "fullname",
      "title": "Nome Completo",
      "required": true,
      "helpMessage": "Inserisci il tuo nome e cognome"
    },
    {
      "type": "email",
      "name": "email",
      "title": "Email",
      "required": true
    },
    {
      "type": "tel",
      "name": "phone",
      "title": "Telefono",
      "required": false
    },
    {
      "type": "textarea",
      "name": "message",
      "title": "Messaggio",
      "required": true,
      "helpMessage": "Inserisci il tuo messaggio"
    },
    {
      "type": "submit",
      "name": "submit",
      "title": "Invia Form"
    }
  ]
}
```

### Esempio con Options

```json
{
  "fields": [
    {
      "type": "text",
      "name": "name",
      "title": "Nome",
      "required": true
    },
    {
      "type": "radio",
      "name": "gender",
      "title": "Genere",
      "required": true
    },
    {
      "type": "select",
      "name": "country",
      "title": "Paese",
      "required": true
    },
    {
      "type": "hidden",
      "name": "formId",
      "value": "contact-form-2024"
    },
    {
      "type": "submit",
      "name": "submit",
      "title": "Invia"
    }
  ]
}
```

## Mappatura Tipi

| JSON Type | AEM Component | Resource Type |
|-----------|---------------|---------------|
| text, email, tel, number, password, textarea, date | Form Text | myNMsite/components/form/text |
| button, submit | Form Button | myNMsite/components/form/button |
| select, dropdown, radio, checkbox | Form Options | myNMsite/components/form/options |
| hidden | Form Hidden | myNMsite/components/form/hidden |

## Come Usare

### 1. Authoring Mode

1. Aggiungi il componente "Form Generator" alla pagina
2. Apri la dialog del componente
3. Inserisci il codice JSON della form nel campo "Codice Form"
4. Imposta un "ID Form" univoco
5. (Opzionale) Configura l'"URL Backend"
6. Abilita "Auto-genera componenti"
7. Salva

### 2. Generazione Automatica

Se "Auto-genera componenti" è abilitato:
- Al salvataggio, il `FormGeneratorListener` intercetta l'evento
- Legge il `formCode` dalla risorsa
- Genera automaticamente i componenti form come children
- I componenti sono marcati con `autoGenerated=true`

### 3. Editing Manuale

Dopo la generazione automatica:
- Ogni componente form ha la sua dialog
- Puoi modificare le proprietà di ogni campo
- Le modifiche manuali non vengono sovrascritte (a meno di rigenerare)

### 4. Submission

Al submit del form:
- I dati vengono inviati al backend URL configurato
- Il `FormProcessorServlet` processa i dati
- (In produzione) Il servlet può chiamare servizi esterni

## Note di Implementazione

### Service User

Il `FormGeneratorListener` richiede un service user con permessi su `/content`.

**Configurazione richiesta:**
```
User ID: formGeneratorService
Permissions: read, write, delete su /content
```

### Sicurezza

- I servlet sono protetti da CSRF token (gestito automaticamente da Sling)
- Validazione JSON nel Sling Model
- Input sanitization nei servlet

### Performance

- Il listener filtra solo eventi su `/content`
- Generazione asincrona via listener (non blocca il salvataggio dialog)
- Pulizia componenti esistenti prima di rigenerare (previene duplicati)

## Sviluppi Futuri

- [ ] Supporto per validazione avanzata (regex, min/max, pattern)
- [ ] Integrazione con Adobe Analytics per tracking submission
- [ ] Export/Import configurazioni form
- [ ] Template form predefiniti
- [ ] Multi-step forms
- [ ] Conditional logic (mostra/nascondi campi)
- [ ] File upload support
- [ ] Integrazione con Adobe Sign per firme elettroniche

## Dipendenze

- AEM Cloud SDK
- Core Components v2.28.0
- Gson 2.10.1 (per parsing JSON)
- SLF4J (logging)

## Struttura Folder

```
myNMsite/
├── ui.apps/
│   └── src/main/content/jcr_root/apps/myNMsite/components/
│       ├── formgenerator/
│       │   ├── .content.xml
│       │   ├── formgenerator.html
│       │   └── _cq_dialog/
│       │       └── .content.xml
│       └── form/
│           ├── text/
│           │   ├── .content.xml
│           │   └── _cq_dialog/.content.xml
│           ├── button/
│           │   ├── .content.xml
│           │   └── _cq_dialog/.content.xml
│           ├── options/
│           │   ├── .content.xml
│           │   └── _cq_dialog/.content.xml
│           └── hidden/
│               ├── .content.xml
│               └── _cq_dialog/.content.xml
└── core/
    └── src/main/java/com/myNMsite/core/
        ├── models/
        │   └── FormGeneratorModel.java
        ├── servlets/
        │   ├── FormGeneratorServlet.java
        │   └── FormProcessorServlet.java
        └── listeners/
            └── FormGeneratorListener.java
```
