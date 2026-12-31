#!/usr/bin/env bash
# Fase 5: textos, scripts, pruebas, lint y compilación. Se detiene en el primer error.
set -euo pipefail

ayuda() {
  cat <<'EOF'
Uso: bash scripts/06_probar_todo.sh [--sin-apk]

Ejecuta en orden y se detiene en el primer error:
  1. bash -n en todos los scripts
  2. Revisión de textos (05_revisar_textos.sh)
  3. Pruebas unitarias
  4. Lint: falla si hay errores que no estaban en el proyecto original
  5. Compilación del APK debug

  --sin-apk   Omite el paso 5.
  -h, --help  Muestra esta ayuda.

Corre en WSL, Linux o macOS, con las herramientas de 00_verificar_entorno.sh.
EOF
}

CON_APK=1
case "${1:-}" in
  "") ;;
  --sin-apk) CON_APK=0 ;;
  -h|--help) ayuda; exit 0 ;;
  *) echo "Opción desconocida: $1" >&2; ayuda >&2; exit 2 ;;
esac

cd "$(dirname "${BASH_SOURCE[0]}")/.."
: "${ANDROID_HOME:?Falta ANDROID_HOME. Ejecuta antes scripts/00_verificar_entorno.sh}"

echo "== 1. Sintaxis de los scripts"
for f in scripts/*.sh; do bash -n "$f"; done

echo "== 2. Textos"
bash scripts/05_revisar_textos.sh

if [ ! -f app/libs/airplaylib.aar ]; then
  echo "== Falta la biblioteca de AirPlay: se compila con build.sh"
  ./build.sh
fi

echo "== 3. Pruebas unitarias"
./gradlew :app:testDebugUnitTest

echo "== 4. Lint"
# lintDebug falla también en el proyecto original; aquí solo cuentan los errores nuevos de :app
INFORME=app/build/reports/lint-results-debug.xml
rm -f "$INFORME"
./gradlew :app:lintDebug || true
[ -f "$INFORME" ] || { echo "Lint no generó su informe" >&2; exit 1; }
python3 - "$INFORME" scripts/lint_original.txt <<'EOF'
import collections
import pathlib
import sys
import xml.etree.ElementTree as ET

previos = collections.Counter(
    l for l in pathlib.Path(sys.argv[2]).read_text(encoding="utf-8").splitlines() if l and not l.startswith("#")
)
actuales, avisos = collections.Counter(), 0
for i in ET.parse(sys.argv[1]).getroot().iter("issue"):
    if i.get("severity") in ("Error", "Fatal"):
        ruta = i.find("location").get("file").replace("\\", "/").split("/app/")[-1]
        actuales[f"{i.get('id')} {ruta}"] += 1
    else:
        avisos += 1
nuevos = actuales - previos
print(f"Lint: {sum(actuales.values())} errores ({sum(nuevos.values())} nuevos), {avisos} avisos")
for e, n in nuevos.items():
    print(f"ERROR NUEVO ({n}): {e}")
sys.exit(1 if nuevos else 0)
EOF

if [ "$CON_APK" -eq 1 ]; then
  echo "== 5. APK"
  bash scripts/02_compilar.sh --solo-gradle
fi
echo "TODO BIEN"
