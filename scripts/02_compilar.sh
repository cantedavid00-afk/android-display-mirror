#!/usr/bin/env bash
# Fase 1: compila el APK debug (biblioteca de AirPlay y luego Gradle) y guarda log y SHA-256.
set -euo pipefail

ayuda() {
  cat <<'EOF'
Uso: bash scripts/02_compilar.sh [--solo-gradle] [--con-release]

Ejecuta build.sh y después ./gradlew assembleDebug.
Deja en logs/ el registro completo y el SHA-256 del APK.

  --solo-gradle  Omite build.sh si app/libs/airplaylib.aar ya existe.
  --con-release  Compila también la versión final sin firma (ver 08_firmar.sh).
  -h, --help     Muestra esta ayuda.

build.sh borra y vuelve a crear /tmp/airplaylib (así viene en el original).
EOF
}

SOLO_GRADLE=0
CON_RELEASE=0
for opcion in "$@"; do
  case "$opcion" in
    --solo-gradle) SOLO_GRADLE=1 ;;
    --con-release) CON_RELEASE=1 ;;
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
APK="app/build/outputs/apk/debug/app-debug.apk"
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
paso "APK debug" ./gradlew assembleDebug --stacktrace

[ -f "$APK" ] || { echo "Gradle terminó, pero no existe $APK" >&2; exit 1; }
(cd "$(dirname "$APK")" && sha256sum "$(basename "$APK")") > logs/app-debug.apk.sha256
{
  echo
  echo "APK:     $APK ($(du -h "$APK" | cut -f1))"
  echo "SHA-256: $(cut -d' ' -f1 logs/app-debug.apk.sha256)"
  echo "Log:     $LOG"
} | tee -a "$LOG"

if [ "$CON_RELEASE" -eq 1 ]; then
  FINAL="app/build/outputs/apk/release/app-release-unsigned.apk"
  rm -f "$FINAL"
  paso "APK final sin firma" ./gradlew assembleRelease --stacktrace
  [ -f "$FINAL" ] || { echo "Gradle terminó, pero no existe $FINAL" >&2; exit 1; }
  (cd "$(dirname "$FINAL")" && sha256sum "$(basename "$FINAL")") | tee logs/app-release-unsigned.apk.sha256
fi
