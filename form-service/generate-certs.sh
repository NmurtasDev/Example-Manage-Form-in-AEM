#!/bin/bash

# Script to generate self-signed certificates for Mutual TLS

CERT_DIR="src/main/resources/keystore"
mkdir -p "$CERT_DIR"

echo "=== Generating Server Keystore ==="
keytool -genkeypair \
    -alias server \
    -keyalg RSA \
    -keysize 2048 \
    -storetype PKCS12 \
    -keystore "$CERT_DIR/server-keystore.p12" \
    -storepass changeit \
    -validity 3650 \
    -dname "CN=form-service,OU=Development,O=NicolaMurtas,L=Rome,ST=Lazio,C=IT" \
    -ext "SAN=dns:localhost,ip:127.0.0.1"

echo ""
echo "=== Exporting Server Certificate ==="
keytool -exportcert \
    -alias server \
    -keystore "$CERT_DIR/server-keystore.p12" \
    -storepass changeit \
    -file "$CERT_DIR/server-cert.cer"

echo ""
echo "=== Generating Client Keystore ==="
keytool -genkeypair \
    -alias client \
    -keyalg RSA \
    -keysize 2048 \
    -storetype PKCS12 \
    -keystore "$CERT_DIR/client-keystore.p12" \
    -storepass changeit \
    -validity 3650 \
    -dname "CN=client,OU=Development,O=NicolaMurtas,L=Rome,ST=Lazio,C=IT"

echo ""
echo "=== Exporting Client Certificate ==="
keytool -exportcert \
    -alias client \
    -keystore "$CERT_DIR/client-keystore.p12" \
    -storepass changeit \
    -file "$CERT_DIR/client-cert.cer"

echo ""
echo "=== Creating Server Truststore (with Client Certificate) ==="
keytool -importcert \
    -alias client \
    -file "$CERT_DIR/client-cert.cer" \
    -keystore "$CERT_DIR/server-truststore.p12" \
    -storepass changeit \
    -storetype PKCS12 \
    -noprompt

echo ""
echo "=== Creating Client Truststore (with Server Certificate) ==="
keytool -importcert \
    -alias server \
    -file "$CERT_DIR/server-cert.cer" \
    -keystore "$CERT_DIR/client-truststore.p12" \
    -storepass changeit \
    -storetype PKCS12 \
    -noprompt

echo ""
echo "=== Certificates generated successfully ==="
echo "Server Keystore:    $CERT_DIR/server-keystore.p12"
echo "Server Truststore:  $CERT_DIR/server-truststore.p12"
echo "Client Keystore:    $CERT_DIR/client-keystore.p12"
echo "Client Truststore:  $CERT_DIR/client-truststore.p12"
echo ""
echo "Password for all keystores: changeit"
echo ""
echo "To test with curl:"
echo "curl --cert $CERT_DIR/client-cert.pem --key $CERT_DIR/client-key.pem --cacert $CERT_DIR/server-cert.cer https://localhost:8443/api/form"
