#!/usr/bin/env bash
# Construit la version publiée (réduite par R8), signée par une clé d'essai jetable créée ici
# et jamais conservée, pour l'essai sur émulateur (tools/ci/essai-version-publiee.sh).
# Tourne dans la tâche de compilation : R8 et l'émulateur ensemble dépassent la mémoire des
# machines hébergées par GitHub (arrêt de la machine constaté le 2/12/2026).
set -euo pipefail
OUT=build/version-publiee
mkdir -p "$OUT"
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
PASSWORD=$(openssl rand -hex 16)
keytool -genkeypair -storetype PKCS12 -keystore "$WORK/essai.jks" -storepass "$PASSWORD" \
  -alias upload -keyalg RSA -keysize 2048 -validity 2 -dname "CN=Essai integration continue" -noprompt
LIRE_PROUST_UPLOAD_STORE_FILE="$WORK/essai.jks" \
LIRE_PROUST_UPLOAD_STORE_PASSWORD="$PASSWORD" \
LIRE_PROUST_UPLOAD_KEY_PASSWORD="$PASSWORD" \
  ./gradlew --console=plain assembleRelease
cp app/build/outputs/apk/release/app-release.apk "$OUT/app-release-essai.apk"
cp app/build/outputs/mapping/release/mapping.txt "$OUT/mapping.txt"
ls -l "$OUT"
