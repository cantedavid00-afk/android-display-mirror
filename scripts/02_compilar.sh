#!/usr/bin/env bash
# Fase 1: compila el APK debug (biblioteca de AirPlay y luego Gradle) y guarda log y SHA-256.
set -euo pipefail

ayuda() {
  cat <<'EOF'
Uso: bash scripts/02_compilar.sh [--solo-gradle] [--final]

Ejecuta build.sh y después Gradle (assembleDebug, o assembleRelease con --final).
Deja en logs/ el registro completo y el SHA-256 del APK.

  --solo-gradle  Omite build.sh si app/libs/airplaylib.aar ya existe.
  --final        Compila la versión final sin firma (ver 08_firmar.sh), no la debug.
  -h, --help     Muestra esta ayuda.

build.sh borra y vuelve a crear /tmp/airplaylib (así viene en el original).
EOF
}

SOLO_GRADLE=0
VARIANTE=debug
TAREA=assembleDebug
ARCHIVO=app-debug.apk
for opcion in "$@"; do
  case "$opcion" in
    --solo-gradle) SOLO_GRADLE=1 ;;
    --final) VARIANTE=release; TAREA=assembleRelease; ARCHIVO=app-release-unsigned.apk ;;
    -h|--help) ayuda; exit 0 ;;
    *) echo "Opción desconocida: $opcion" >&2; ayuda >&2; exit 2 ;;
  esac
done

cd "$(dirname "${BASH_SOURCE[0]}")/.."
case "$(uname -s)" in
  Linux|Darwin) ;;
  *) echo "Compila en WSL, Linux o macOS: build.sh no es compatible con Git Bash." >&2; exit 1 ;;
esac
: "${ANDROID_HOME:?Falta ANDROID_HOME. Ejecuta antes scripts/00_verificar_entorno.sh}"

AAR="app/libs/airplaylib.aar"
APK="app/build/outputs/apk/$VARIANTE/$ARCHIVO"
mkdir -p logs
LOG="logs/compilar_$(date +%Y%m%d_%H%M%S).log"

paso() { # $1 = nombre, resto = comando
  local nombre="$1" inicio=$SECONDS
  shift
  echo "== $nombre: $*" | tee -a "$LOG"
  if ! "$@" 2>&1 | tee -a "$LOG"; then
    echo "FALLÓ: $nombre. Registro completo: $LOG" >&2
    exit 1
  fi
  echo "== $nombre terminó en $((SECONDS - inicio)) s" | tee -a "$LOG"
}

{
  echo "Commit: $(git rev-parse HEAD)"
  echo "Cambios sin guardar: $(git status --porcelain --untracked-files=no | wc -l)"
  java -version 2>&1 | head -n 1
  go version
} | tee "$LOG"

if [ "$SOLO_GRADLE" -eq 1 ] && [ -f "$AAR" ]; then
  echo "== Se omite build.sh: ya existe $AAR" | tee -a "$LOG"
else
  paso "Biblioteca de AirPlay" ./build.sh
fi

rm -f "$APK"  # evita confundir un APK viejo con el nuevo
paso "APK $VARIANTE" ./gradlew "$TAREA" --stacktrace

[ -f "$APK" ] || { echo "Gradle terminó, pero no existe $APK" >&2; exit 1; }
(cd "$(dirname "$APK")" && sha256sum "$(basename "$APK")") > "logs/$ARCHIVO.sha256"
{
  echo
  echo "APK:     $APK ($(du -h "$APK" | cut -f1))"
  echo "SHA-256: $(cut -d' ' -f1 "logs/$ARCHIVO.sha256")"
  echo "Log:     $LOG"
} | tee -a "$LOG"
