#!/bin/bash

# Script per testare gli endpoint del Form Service

BASE_URL="https://localhost:8443"
CERT_DIR="src/main/resources/keystore"

# Colors for output
GREEN='\033[0.32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo "============================================"
echo "  Form Service API Test Script"
echo "============================================"
echo ""

# Check if certificates exist
if [ ! -f "$CERT_DIR/client-cert.pem" ]; then
    echo -e "${YELLOW}Converting client certificate to PEM format...${NC}"
    openssl pkcs12 -in "$CERT_DIR/client-keystore.p12" \
        -out "$CERT_DIR/client-cert.pem" \
        -clcerts -nokeys -password pass:changeit
fi

if [ ! -f "$CERT_DIR/client-key.pem" ]; then
    echo -e "${YELLOW}Converting client key to PEM format...${NC}"
    openssl pkcs12 -in "$CERT_DIR/client-keystore.p12" \
        -out "$CERT_DIR/client-key.pem" \
        -nocerts -nodes -password pass:changeit
    echo ""
fi

# Test 1: Get all forms
echo -e "${YELLOW}Test 1: GET /api/form - List all forms${NC}"
curl -k --cert "$CERT_DIR/client-cert.pem" \
     --key "$CERT_DIR/client-key.pem" \
     -s "$BASE_URL/api/form" | jq '.'
echo -e "\n"

# Test 2: Get registration form definition
echo -e "${YELLOW}Test 2: GET /api/form/registration - Get form definition${NC}"
curl -k --cert "$CERT_DIR/client-cert.pem" \
     --key "$CERT_DIR/client-key.pem" \
     -s "$BASE_URL/api/form/registration" | jq '.'
echo -e "\n"

# Test 3: Get registration form fields
echo -e "${YELLOW}Test 3: GET /api/form/registration/fields - Get field names${NC}"
curl -k --cert "$CERT_DIR/client-cert.pem" \
     --key "$CERT_DIR/client-key.pem" \
     -s "$BASE_URL/api/form/registration/fields" | jq '.'
echo -e "\n"

# Test 4: Validate valid data
echo -e "${YELLOW}Test 4: POST /api/form/validate - Valid data${NC}"
curl -k --cert "$CERT_DIR/client-cert.pem" \
     --key "$CERT_DIR/client-key.pem" \
     -X POST "$BASE_URL/api/form/validate" \
     -H "Content-Type: application/json" \
     -s -d '{
       "formName": "registration",
       "formData": {
         "fullName": "Mario Rossi",
         "email": "mario.rossi@example.com",
         "age": 25,
         "country": "IT"
       }
     }' | jq '.'
echo -e "\n"

# Test 5: Validate invalid data (missing required fields)
echo -e "${YELLOW}Test 5: POST /api/form/validate - Invalid data (missing fields)${NC}"
curl -k --cert "$CERT_DIR/client-cert.pem" \
     --key "$CERT_DIR/client-key.pem" \
     -X POST "$BASE_URL/api/form/validate" \
     -H "Content-Type: application/json" \
     -s -d '{
       "formName": "registration",
       "formData": {
         "fullName": "AB",
         "age": 15
       }
     }' | jq '.'
echo -e "\n"

# Test 6: Validate contact form
echo -e "${YELLOW}Test 6: POST /api/form/validate - Contact form${NC}"
curl -k --cert "$CERT_DIR/client-cert.pem" \
     --key "$CERT_DIR/client-key.pem" \
     -X POST "$BASE_URL/api/form/validate" \
     -H "Content-Type: application/json" \
     -s -d '{
       "formName": "contact",
       "formData": {
         "name": "Luigi Verdi",
         "email": "luigi@example.com",
         "subject": "support",
         "message": "Ciao, ho bisogno di aiuto con il servizio. Grazie!",
         "priority": "medium"
       }
     }' | jq '.'
echo -e "\n"

# Test 7: Get contact form fields
echo -e "${YELLOW}Test 7: GET /api/form/contact/fields - Get contact form field names${NC}"
curl -k --cert "$CERT_DIR/client-cert.pem" \
     --key "$CERT_DIR/client-key.pem" \
     -s "$BASE_URL/api/form/contact/fields" | jq '.'
echo -e "\n"

# Test 8: Test non-existent form
echo -e "${YELLOW}Test 8: GET /api/form/nonexistent - Test 404${NC}"
curl -k --cert "$CERT_DIR/client-cert.pem" \
     --key "$CERT_DIR/client-key.pem" \
     -s -w "\nHTTP Status: %{http_code}\n" \
     "$BASE_URL/api/form/nonexistent"
echo -e "\n"

echo "============================================"
echo -e "${GREEN}All tests completed!${NC}"
echo "============================================"
