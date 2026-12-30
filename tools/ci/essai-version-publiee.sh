#!/usr/bin/env bash
# Essai de la version publiée (réduite par R8) sur l'émulateur de l'intégration continue.
#
# La version publiée n'est pas couverte par les tests instrumentés, qui tournent sur la
# version de développement. Ce script vérifie que R8 n'a rien retiré d'utile :
#   1. installation de l'APK construit par tools/ci/construire-version-publiee.sh
#      (signé par une clé d'essai jetable) et ouverture de l'application ;
#   2. une page de texte s'affiche (identifiant « page_text ») ;
#   3. le sommaire s'ouvre, puis une recherche « madeleine » donne des résultats
#      (base SQLite et index FTS4 sous R8) ;
#   4. aucune erreur fatale de l'application dans le journal.
# Les captures et l'arbre de l'interface sont déposés dans build/essai-version-publiee/.
set -euo pipefail

PACKAGE=fr.lireproust.app
ACTIVITY=fr.samp.proustreader.MainActivity
OUT=build/essai-version-publiee
mkdir -p "$OUT"

APK=${1:-build/version-publiee/app-release-essai.apk}
test -f "$APK"
ls -l "$APK"

adb uninstall "$PACKAGE" >/dev/null 2>&1 || true
adb install -r "$APK"
adb logcat -c
# Android affiche une bulle « Viewing full screen » la première fois qu'une application masque
# ses barres ; elle recouvrait l'écran de recherche. On la déclare déjà vue.
adb shell settings put secure immersive_mode_confirmations confirmed || true

dump() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 || true
  adb shell cat /sdcard/ui.xml 2>/dev/null > "$OUT/ui.xml" || true
}

has_id() { grep -q "resource-id=\"$1\"" "$OUT/ui.xml"; }

wait_for() {
  local id=$1 tries=${2:-45}
  for _ in $(seq "$tries"); do
    dump
    if has_id "$id"; then return 0; fi
    # Bulle système apparue malgré tout : on la referme.
    if has_id "com.android.systemui:id/ok"; then tap "com.android.systemui:id/ok"; fi
    sleep 2
  done
  echo "Élément « $id » introuvable" >&2
  cp "$OUT/ui.xml" "$OUT/ui-echec-$id.xml" || true
  adb exec-out screencap -p > "$OUT/echec-$id.png" || true
  return 1
}

tap() {
  local id=$1 center
  center=$(python3 - "$OUT/ui.xml" "$id" <<'PY'
import re, sys
xml = open(sys.argv[1], encoding="utf-8", errors="replace").read()
m = re.search(r'resource-id="%s"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"' % re.escape(sys.argv[2]), xml)
if not m:
    sys.exit(1)
x1, y1, x2, y2 = map(int, m.groups())
print((x1 + x2) // 2, (y1 + y2) // 2)
PY
  )
  adb shell input tap $center
}

# Ouvre un écran par un bouton de la barre du lecteur. La barre se masque seule après quelques
# secondes : sur un émulateur lent, elle peut disparaître entre la lecture de l'écran et le toucher,
# qui tombe alors sur la page. On recommence donc jusqu'à ce que l'écran voulu soit ouvert.
open_from_bar() {
  local button=$1 target=$2
  for _ in $(seq 8); do
    dump
    if has_id "$target"; then return 0; fi
    if has_id "$button"; then
      tap "$button"
      if wait_for "$target" 4 2>/dev/null; then return 0; fi
    elif has_id page_text; then
      tap page_text
    fi
    sleep 1
  done
  wait_for "$target" 5
}

adb shell am start -W -n "$PACKAGE/$ACTIVITY"
wait_for page_text
adb exec-out screencap -p > "$OUT/01-lecture.png"

open_from_bar navigation_open table_of_contents
adb exec-out screencap -p > "$OUT/02-sommaire.png"
adb shell input keyevent KEYCODE_BACK
sleep 1
open_from_bar search_open search_field
tap search_field
adb shell input text madeleine
wait_for search_result 30
adb exec-out screencap -p > "$OUT/03-recherche.png"

if ! adb shell pidof "$PACKAGE" >/dev/null; then
  echo "L'application ne tourne plus" >&2; exit 1
fi
adb logcat -d > "$OUT/logcat.txt"
if grep -A20 "FATAL EXCEPTION" "$OUT/logcat.txt" | grep -q "$PACKAGE"; then
  echo "Erreur fatale de l'application dans le journal" >&2
  grep -A30 "FATAL EXCEPTION" "$OUT/logcat.txt" >&2
  exit 1
fi
echo "Version publiée (R8) : ouverture, sommaire et recherche vérifiés."
