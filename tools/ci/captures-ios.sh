#!/usr/bin/env bash
# Installe l'application iOS sur un simulateur iPhone et un simulateur iPad, l'ouvre et
# enregistre une capture de chaque écran dans build/captures-ios/ (artefact de l'exécution).
# Usage : tools/ci/captures-ios.sh chemin/vers/LireProust.app
set -euo pipefail
app="$1"
out="build/captures-ios"
mkdir -p "$out"

choose_device() {
  # Premier appareil disponible dont le nom commence par $1 (« iPhone » ou « iPad »).
  xcrun simctl list devices available -j | python3 -c '
import json, sys
prefix = sys.argv[1]
devices = json.load(sys.stdin)["devices"]
runtimes = sorted((r for r in devices if "iOS" in r), reverse=True)
for runtime in runtimes:
    for device in devices[runtime]:
        if device["name"].startswith(prefix) and device.get("isAvailable", True):
            print(device["udid"], device["name"], sep="\t")
            sys.exit(0)
sys.exit(1)
' "$1"
}

for family in iPhone iPad; do
  line=$(choose_device "$family")
  udid=${line%%$'\t'*}
  name=${line#*$'\t'}
  echo "Simulateur $family : $name ($udid)"
  xcrun simctl boot "$udid" || true
  xcrun simctl bootstatus "$udid" -b
  xcrun simctl install "$udid" "$app"
  slug=$(echo "$family" | tr '[:upper:]' '[:lower:]')
  # Le simulateur juste démarré refuse parfois l'ouverture (« denied by service delegate ») :
  # on réessaie quelques fois.
  for essai in 1 2 3 4; do
    if xcrun simctl launch --stderr="$out/$slug-stderr.txt" "$udid" fr.lireproust.app; then break; fi
    [ "$essai" = 4 ] && exit 1
    sleep 20
  done
  # Ouverture de la base et première pagination.
  sleep 20
  slug=$(echo "$family" | tr '[:upper:]' '[:lower:]')
  xcrun simctl io "$udid" screenshot "$out/$slug-01-ouverture.png"
  xcrun simctl spawn "$udid" log show --last 2m --predicate 'process == "LireProust"' --style compact \
    > "$out/$slug-journal.txt" 2>&1 || true
  services=$(xcrun simctl spawn "$udid" launchctl list || true)
  if ! grep -q "fr.lireproust.app" <<<"$services"; then
    echo "L'application s'est arrêtée sur $name : voir $out/$slug-journal.txt" >&2
    # Rapport de plantage (Kotlin/Native écrit l'exception sur la sortie d'erreur, iOS le rapport .ips).
    rapport=$(ls -t "$HOME"/Library/Logs/DiagnosticReports/LireProust*.ips 2>/dev/null | head -1 || true)
    if [ -n "$rapport" ]; then
      { echo "=== $rapport"; head -c 60000 "$rapport"; } > "$out/$slug-plantage.txt"
      grep -E '"(type|signal|subtype)"|Kotlin|kfun:' "$rapport" | head -40 >&2 || true
    fi
    exit 1
  fi
  xcrun simctl shutdown "$udid" || true
done
ls -l "$out"
