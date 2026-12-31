#!/usr/bin/env bash
# Fase 3: comprueba que la traducción al español esté completa y sea válida.
set -euo pipefail

ayuda() {
  cat <<'EOF'
Uso: bash scripts/05_revisar_textos.sh

Compara res/values/strings.xml con res/values-es/strings.xml y falla si:
  - falta una clave, sobra una o hay una repetida;
  - se tradujo una clave marcada translatable="false";
  - no coinciden los parámetros (%s, %d, %1$s...);
  - un texto tiene un salto de línea real, que Android ignora, en vez de \n;
  - hay texto visible escrito directo en un layout, un menú o un Toast.

  -h, --help  Muestra esta ayuda.
EOF
}

case "${1:-}" in
  "") ;;
  -h|--help) ayuda; exit 0 ;;
  *) echo "Opción desconocida: $1" >&2; ayuda >&2; exit 2 ;;
esac

cd "$(dirname "${BASH_SOURCE[0]}")/.."
PY=""
for p in python3 python; do
  if command -v "$p" >/dev/null && "$p" -c 'import sys; sys.exit(sys.version_info < (3, 8))' 2>/dev/null; then PY="$p"; break; fi
done
[ -n "$PY" ] || { echo "Falta Python 3.8 o superior" >&2; exit 1; }

PYTHONIOENCODING=utf-8 "$PY" - <<'EOF'
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

RES = pathlib.Path("app/src/main/res")
JAVA = pathlib.Path("app/src/main/java")
PARAM = re.compile(r"%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])")
errores = []


def leer(ruta):
    textos, fijos = {}, set()
    for nodo in ET.parse(ruta).getroot():
        nombre = nodo.get("name")
        if nombre in textos:
            errores.append(f"{ruta}: clave repetida: {nombre}")
        if nodo.tag == "string":
            textos[nombre] = "".join(nodo.itertext())
        else:  # plurals o string-array
            textos[nombre] = "\n".join("".join(i.itertext()) for i in nodo)
        if nodo.tag == "string" and "\n" in textos[nombre].strip():
            errores.append(f"{ruta}: salto de línea real en {nombre}: Android lo ignora, usa \\\\n")
        if nodo.get("translatable") == "false":
            fijos.add(nombre)
    return textos, fijos


def params(texto):
    return sorted(PARAM.findall(texto))


base, fijos = leer(RES / "values/strings.xml")
es, _ = leer(RES / "values-es/strings.xml")

for k in sorted(base.keys() - es.keys() - fijos):
    errores.append(f"falta en español: {k}")
for k in sorted(es.keys() - base.keys()):
    errores.append(f"sobra en español: {k}")
for k in sorted(es.keys() & fijos):
    errores.append(f"no se debe traducir: {k}")
for k in sorted(base.keys() & es.keys()):
    if params(base[k]) != params(es[k]):
        errores.append(f"parámetros distintos en {k}: {base[k]!r} / {es[k]!r}")
    if not es[k].strip():
        errores.append(f"texto vacío: {k}")

fijo_xml = re.compile(r'android:(?:text|hint|title|contentDescription|label)="(?![@?])([^"]*[A-Za-z][^"]*)"')
for ruta in sorted([*RES.glob("layout*/*.xml"), *RES.glob("menu*/*.xml")]):
    for n, linea in enumerate(ruta.read_text(encoding="utf-8").splitlines(), 1):
        for t in fijo_xml.findall(linea):
            errores.append(f"{ruta}:{n}: texto fijo: {t!r}")

fijo_java = re.compile(r'(?:makeText|setTitle|setMessage|setHint|setText|setContentTitle|setContentText)\([^;"]*"([^"]*[A-Za-z][^"]*)"')
for ruta in sorted(JAVA.rglob("*.java")):
    codigo = ruta.read_text(encoding="utf-8")
    for m in fijo_java.finditer(codigo):
        if not re.search("[A-Za-z]", re.sub(r"\\.", "", m.group(1))):
            continue  # solo escapes (salto de línea)
        errores.append(f"{ruta}:{codigo.count(chr(10), 0, m.start()) + 1}: texto fijo: {m.group(1)!r}")

for e in errores:
    print("ERROR:", e)
print(f"Textos: {len(base)} en total, {len(fijos)} no traducibles, {len(es)} en español. Errores: {len(errores)}.")
sys.exit(1 if errores else 0)
EOF
