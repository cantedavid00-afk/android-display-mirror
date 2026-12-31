#!/usr/bin/env bash
# Fase 2: instala un APK por USB sin borrar datos.
set -euo pipefail

ayuda() {
  cat <<'EOF'
Uso: bash scripts/03_instalar.sh [-s SERIE] [APK]

Instala el APK en el celular conectado y conserva los datos de la app.
Funciona en Git Bash y en WSL (usa adb.exe si no hay adb).

  APK         Archivo a instalar. Por defecto, el último compilado o descargado.
  -s SERIE    Celular a usar cuando hay más de uno (ver: adb devices).
  -h, --help  Muestra esta ayuda.

Nunca desinstala nada por su cuenta.
EOF
}

SERIE=""
APK=""
while [ $# -gt 0 ]; do
  case "$1" in
    -h|--help) ayuda; exit 0 ;;
    -s) [ $# -ge 2 ] || { echo "Falta la serie después de -s" >&2; exit 2; }; SERIE="$2"; shift 2 ;;
    -*) echo "Opción desconocida: $1" >&2; ayuda >&2; exit 2 ;;
    *) APK="$1"; shift ;;
  esac
done

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
if [ -z "$APK" ]; then
  # el más reciente entre lo compilado aquí y lo descargado de GitHub
  APK="$(find "$RAIZ/app/build/outputs/apk" "$RAIZ/logs" -name '*.apk' -printf '%T@ %p\n' 2>/dev/null | sort -rn | head -n 1 | cut -d' ' -f2- || true)"
fi
[ -n "$APK" ] && [ -f "$APK" ] || { echo "No encontré el APK: ${APK:-ninguno compilado ni descargado}" >&2; exit 1; }

if command -v adb >/dev/null; then ADB=adb
elif command -v adb.exe >/dev/null; then ADB=adb.exe
else echo "Falta adb. Ejecuta antes scripts/00_verificar_entorno.sh" >&2; exit 1; fi

mapfile -t equipos < <("$ADB" devices | tr -d '\r' | awk '$2 == "device" {print $1}')
if [ -z "$SERIE" ]; then
  case "${#equipos[@]}" in
    0) echo "No hay ningún celular listo. Conéctalo por USB, activa la depuración USB y acepta el aviso en su pantalla." >&2; exit 1 ;;
    1) SERIE="${equipos[0]}" ;;
    *) echo "Hay varios equipos; elige uno con -s:" >&2; printf '  %s\n' "${equipos[@]}" >&2; exit 1 ;;
  esac
fi

# adb.exe necesita rutas de Windows cuando se llama desde WSL
RUTA="$APK"
if [ "$ADB" = adb.exe ] && command -v wslpath >/dev/null; then RUTA="$(wslpath -w "$APK")"; fi

en_equipo() { MSYS_NO_PATHCONV=1 "$ADB" -s "$SERIE" shell "$@" | tr -d '\r'; }
echo "Equipo:  $(en_equipo getprop ro.product.model) (Android $(en_equipo getprop ro.build.version.release))"
echo "APK:     $APK"
echo "SHA-256: $(sha256sum "$APK" | cut -d' ' -f1)"

if salida="$("$ADB" -s "$SERIE" install -r "$RUTA" 2>&1)"; then
  echo "Instalado."
else
  echo "$salida" >&2
  case "$salida" in
    *UPDATE_INCOMPATIBLE*)
      echo "Ya hay una versión firmada con otra llave. Habría que desinstalarla, y eso borra sus ajustes y emparejamientos: decídelo tú." >&2 ;;
    *DUPLICATE_PERMISSION*)
      echo "Otra app instalada ya declara el mismo permiso (por ejemplo, la Mirror original)." >&2 ;;
  esac
  exit 1
fi
