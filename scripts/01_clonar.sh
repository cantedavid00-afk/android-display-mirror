#!/usr/bin/env bash
# Fase 1: clona el fork con sus submódulos y deja lista la rama es-simple.
set -euo pipefail

FORK="https://github.com/cantedavid00-afk/android-display-mirror.git"
ORIGINAL="https://github.com/jqssun/android-display-mirror.git"
RAMA="es-simple"

ayuda() {
  cat <<EOF
Uso: bash scripts/01_clonar.sh [DESTINO]

Clona el fork en la rama $RAMA, con todos los submódulos.

  DESTINO     Carpeta nueva (por defecto: ~/android-display-mirror).
  -h, --help  Muestra esta ayuda.

Si DESTINO ya existe, no lo toca y termina con error.
EOF
}

case "${1:-}" in
  -h|--help) ayuda; exit 0 ;;
  -*) echo "Opción desconocida: $1" >&2; ayuda >&2; exit 2 ;;
esac
DESTINO="${1:-$HOME/android-display-mirror}"

command -v git >/dev/null || { echo "Falta git. Ejecuta antes 00_verificar_entorno.sh" >&2; exit 1; }
if [ -e "$DESTINO" ]; then
  echo "Ya existe: $DESTINO" >&2
  echo "Para actualizarlo: cd \"$DESTINO\" && git pull --ff-only && git submodule update --init --recursive" >&2
  exit 1
fi

git clone --branch "$RAMA" --recurse-submodules --jobs 8 "$FORK" "$DESTINO"
cd "$DESTINO"
git remote add upstream "$ORIGINAL"
git remote set-url --push upstream NO_SUBIR

# git marca con "-" un submódulo ausente y con "+" uno en otro commit
if git submodule status --recursive | grep -E '^[-+]'; then
  echo "Hay submódulos incompletos (lista de arriba)." >&2
  exit 1
fi

echo
echo "Listo: $DESTINO"
echo "Rama:       $(git branch --show-current)"
echo "Commit:     $(git log -1 --format='%h %s')"
echo "Submódulos: $(git submodule status --recursive | wc -l)"
