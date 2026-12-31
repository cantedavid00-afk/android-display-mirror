#!/usr/bin/env bash
# Fase 5: firma en tu computadora el APK final que GitHub compila sin firma.
set -euo pipefail

ayuda() {
  cat <<'AYUDA'
Uso: bash scripts/08_firmar.sh --crear-llave [LLAVE]
     bash scripts/08_firmar.sh APK_SIN_FIRMA [LLAVE]

  --crear-llave  Crea tu llave de firma. Hazlo una sola vez.
  APK_SIN_FIRMA  Archivo app-release-unsigned.apk descargado de GitHub.
  LLAVE          Por defecto, ~/llaves/espejo.jks (fuera del proyecto).
  -h, --help     Muestra esta ayuda.

Las contraseñas se escriben en esta terminal cuando se piden: el script no las
guarda. Respalda la llave y su contraseña. Si las pierdes, no podrás actualizar
la app sin desinstalarla.
AYUDA
}

[ $# -ge 1 ] || { ayuda >&2; exit 2; }
case "$1" in -h|--help) ayuda; exit 0 ;; --crear-llave) ;; -*) echo "Opción desconocida: $1" >&2; ayuda >&2; exit 2 ;; esac
RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LLAVE="${2:-$HOME/llaves/espejo.jks}"
mkdir -p "$(dirname "$LLAVE")"
LLAVE="$(cd "$(dirname "$LLAVE")" && pwd)/$(basename "$LLAVE")"
case "$LLAVE" in "$RAIZ"/*) echo "La llave no debe estar dentro del proyecto: podría terminar en GitHub." >&2; exit 1 ;; esac

if [ "$1" = --crear-llave ]; then
  command -v keytool >/dev/null || { echo "Falta keytool (viene con el JDK)" >&2; exit 1; }
  [ ! -e "$LLAVE" ] || { echo "Ya existe $LLAVE: no la reemplazo." >&2; exit 1; }
  keytool -genkeypair -keystore "$LLAVE" -alias espejo -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Espejo"
  echo "Llave creada: $LLAVE. Respáldala junto con su contraseña."
  exit 0
fi

APK="$1"
[ -f "$APK" ] || { echo "No existe $APK" >&2; exit 1; }
[ -f "$LLAVE" ] || { echo "No existe $LLAVE. Créala con: bash scripts/08_firmar.sh --crear-llave" >&2; exit 1; }
SDK="${ANDROID_HOME:-${LOCALAPPDATA:-}/Android/Sdk}"
FIRMADOR="$(find "$SDK/build-tools" -maxdepth 2 \( -name apksigner.bat -o -name apksigner \) 2>/dev/null | sort -V | tail -n 1)"
[ -n "$FIRMADOR" ] || { echo "No encontré apksigner en $SDK/build-tools" >&2; exit 1; }

VERSION="$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' "$RAIZ/app/build.gradle")"
SALIDA="$RAIZ/logs/espejo-$VERSION.apk"
"$FIRMADOR" sign --v4-signing-enabled false --ks "$LLAVE" --out "$SALIDA" "$APK"
"$FIRMADOR" verify --print-certs "$SALIDA" | grep -E 'SHA-256' || true
(cd "$RAIZ/logs" && sha256sum "$(basename "$SALIDA")" | tee "$(basename "$SALIDA").sha256")
echo "APK firmado: $SALIDA"
