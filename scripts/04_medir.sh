#!/usr/bin/env bash
# Fase 2: guarda memoria, temperatura, proyección y registro de la app en logs/.
set -euo pipefail

ayuda() {
  cat <<'EOF'
Uso: bash scripts/04_medir.sh [opciones] ETIQUETA

Toma una muestra del celular conectado (tarda unos segundos) y la guarda en
logs/medicion_ETIQUETA_FECHA/. Ejemplo de ETIQUETA: s22_1080p60

  --minutos N   Repite la muestra cada 30 s durante N minutos (por ejemplo, 10).
  --app ID      App a medir. Por defecto, la que esté abierta de las dos conocidas.
  -s SERIE      Celular a usar cuando hay más de uno.
  -h, --help    Muestra esta ayuda.

Los archivos se quedan en tu computadora: logs/ no se sube a GitHub.
Las estadísticas de red y decodificación se leen en Moonlight, en la tablet.
EOF
}

APPS=(io.github.cantedavid00afk.espejo io.github.jqssun.displaymirror)
SERIE=""
APP=""
MINUTOS=0
ETIQUETA=""
while [ $# -gt 0 ]; do
  case "$1" in
    -h|--help) ayuda; exit 0 ;;
    -s|--app|--minutos)
      [ $# -ge 2 ] || { echo "Falta el valor de $1" >&2; exit 2; }
      case "$1" in -s) SERIE="$2" ;; --app) APP="$2" ;; --minutos) MINUTOS="$2" ;; esac
      shift 2 ;;
    -*) echo "Opción desconocida: $1" >&2; ayuda >&2; exit 2 ;;
    *) ETIQUETA="$1"; shift ;;
  esac
done
[[ "$MINUTOS" =~ ^[0-9]+$ ]] || { echo "--minutos debe ser un número entero" >&2; exit 2; }
[[ "$ETIQUETA" =~ ^[A-Za-z0-9_-]+$ ]] || { echo "Falta la ETIQUETA (solo letras, números, - y _)" >&2; exit 2; }

if command -v adb >/dev/null; then ADB=adb
elif command -v adb.exe >/dev/null; then ADB=adb.exe
else echo "Falta adb. Ejecuta antes scripts/00_verificar_entorno.sh" >&2; exit 1; fi
if [ -z "$SERIE" ]; then
  mapfile -t equipos < <("$ADB" devices | tr -d '\r' | awk '$2 == "device" {print $1}')
  [ "${#equipos[@]}" -eq 1 ] || { echo "Equipos listos: ${#equipos[@]}. Conecta uno solo o elige con -s." >&2; exit 1; }
  SERIE="${equipos[0]}"
fi
sh_() { MSYS_NO_PATHCONV=1 "$ADB" -s "$SERIE" shell "$@" </dev/null | tr -d '\r'; }

if [ -z "$APP" ]; then
  for id in "${APPS[@]}"; do
    if [ -n "$(sh_ pidof "$id" || true)" ]; then APP="$id"; break; fi
  done
fi
PID="$(sh_ pidof "${APP:-ninguna}" | awk '{print $1}' || true)"
[ -n "$PID" ] || { echo "La app no está abierta en el celular. Ábrela e inicia la transmisión." >&2; exit 1; }

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)/logs/medicion_${ETIQUETA}_$(date +%Y%m%d_%H%M%S)"
mkdir -p "$DIR"
{
  echo "Equipo: $(sh_ getprop ro.product.model)"
  echo "Android: $(sh_ getprop ro.build.version.release) (SDK $(sh_ getprop ro.build.version.sdk))"
  echo "App: $APP"
  echo "Versión: $(sh_ dumpsys package "$APP" | sed -n 's/^ *versionName=//p' | head -n 1)"
} | tee "$DIR/equipo.txt"

CSV="$DIR/resumen.csv"
echo "hora,pid,memoria_pss_kb,estado_termico,bateria_pct,bateria_c" > "$CSV"

muestra() { # $1 = número de muestra
  local n="$1" pid mem termico bat
  pid="$(sh_ pidof "$APP" | awk '{print $1}' || true)"
  sh_ dumpsys meminfo "$APP" > "$DIR/meminfo_$n.txt"
  sh_ dumpsys thermalservice > "$DIR/thermal_$n.txt" || true
  sh_ dumpsys media_projection > "$DIR/media_projection_$n.txt" || true
  bat="$(sh_ dumpsys battery)"
  mem="$(awk '/TOTAL PSS:/ {print $3; exit} /^ *TOTAL +[0-9]/ {print $2; exit}' "$DIR/meminfo_$n.txt")"
  termico="$(sed -n 's/^Thermal Status: //p' "$DIR/thermal_$n.txt" | head -n 1)"
  echo "$(date +%T),${pid:-cerrada},${mem:-?},${termico:-?},$(awk '/^ *level:/ {print $2}' <<<"$bat"),$(awk '/^ *temperature:/ {print $2 / 10}' <<<"$bat")" | tee -a "$CSV"
}

echo "hora,pid,memoria_pss_kb,estado_termico,bateria_pct,bateria_c"
muestra 1
if [ "$MINUTOS" -gt 0 ]; then
  fin=$((SECONDS + MINUTOS * 60))
  n=2
  while [ "$SECONDS" -lt "$fin" ]; do
    sleep 30
    muestra "$n"
    n=$((n + 1))
  done
fi

# solo el registro de la app, para no guardar datos de otras
sh_ logcat -d --pid="$PID" > "$DIR/logcat.txt" || true
echo "Guardado en: $DIR"
