# Form Service - Quick Start Guide

## ✅ Progetto Completato!

Microservizio Spring Boot per gestione e validazione form con Mutual TLS Authentication.

## 🚀 Avvio Rapido

### 1. Avvia il servizio

```bash
cd form-service
mvn spring-boot:run
```

Il servizio sarà disponibile su: **https://localhost:8443**

### 2. Test con curl

Prima esporta i certificati in PEM (solo la prima volta):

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

Poi usa lo script di test:

```bash
./test-api.sh
```

oppure testa manualmente:

```bash
# Lista tutti i form
curl -k --cert src/main/resources/keystore/client-cert.pem \
     --key src/main/resources/keystore/client-key.pem \
     https://localhost:8443/api/form

# Ottieni definizione form registration
curl -k --cert src/main/resources/keystore/client-cert.pem \
     --key src/main/resources/keystore/client-key.pem \
     https://localhost:8443/api/form/registration

# Valida dati form
curl -k --cert src/main/resources/keystore/client-cert.pem \
     --key src/main/resources/keystore/client-key.pem \
     -X POST https://localhost:8443/api/form/validate \
     -H "Content-Type: application/json" \
     -d '{
       "formName": "registration",
       "formData": {
         "fullName": "Mario Rossi",
         "email": "mario@example.com",
         "age": 25,
         "country": "IT"
       }
     }'
```

## 📋 Endpoint Disponibili

| Endpoint | Metodo | Descrizione |
|----------|--------|-------------|
| `/api/form` | GET | Lista tutti i form disponibili |
| `/api/form/{formName}` | GET | Definizione completa del form con tutti i campi |
| `/api/form/{formName}/fields` | GET | Solo i nomi dei campi del form |
| `/api/form/validate` | POST | Valida i dati contro la definizione del form |

## 📝 Form Disponibili

### 1. Registration Form (`registration`)
- **fullName** (TEXT, required): Nome completo (min 3, max 100 caratteri)
- **email** (EMAIL, required): Email valida
- **age** (NUMBER, required): Età (18-120)
- **country** (SELECT, required): Paese (IT, US, UK, FR, DE)
- **gender** (RADIO_GROUP, optional): Genere
- **interests** (SELECT, optional): Interessi

### 2. Contact Form (`contact`)
- **name** (TEXT, required): Nome (2-50 caratteri)
- **email** (EMAIL, required): Email valida
- **subject** (SELECT, required): Oggetto
- **message** (TEXTAREA, required): Messaggio (10-1000 caratteri)
- **priority** (RADIO_GROUP, required): Priorità

## 🔒 Mutual TLS

Il servizio richiede **autenticazione client certificate**:

- **Server Certificate**: CN=form-service
- **Client Certificate**: CN=client
- **Password keystore**: changeit

I certificati sono già generati in `src/main/resources/keystore/`

## 🛠️ Tecnologie

- Spring Boot 3.2.0
- Java 21
- Spring Security (Mutual TLS)
- Lombok
- Maven

## 📚 Documentazione Completa

Vedi [README.md](README.md) per:
- Istruzioni dettagliate
- Esempi di request/response
- Configurazione avanzata
- Troubleshooting
- Come aggiungere nuovi form

## ✨ Features

✅ Mutual TLS Authentication
✅ 3 REST Endpoints (GET form, GET fields, POST validate)
✅ Campi complessi (SELECT, RADIO_GROUP, TEXT, EMAIL, NUMBER)
✅ Validazione avanzata (required, min/max, pattern)
✅ 2 Form predefiniti (registration, contact)
✅ Certificati SSL auto-generati
✅ Script di test incluso

## 🎯 Prossimi Passi

1. Avvia il servizio: `mvn spring-boot:run`
2. Esegui i test: `./test-api.sh`
3. Leggi il README completo per maggiori dettagli
4. Personalizza i form in `FormRepository.java`

---

**Author**: Nicola Murtas
**Email**: portfolio@nicolamurtas.net
