#!/usr/bin/env bash
# Fase 0: comprueba si este equipo puede compilar Mirror. Solo lee; no instala ni cambia nada.
set -euo pipefail

# Versiones que pide el repositorio original en el commit 9341986
JDK_REQ=21                  # .github/workflows/apk.yml:30
GO_REQ="1.25.10"            # .github/workflows/apk.yml:36
NDK_REQ="27.0.12077973"     # app/build.gradle:15
CMAKE_REQ="4.1.2"           # app/build.gradle:77
SDK_REQ=37                  # app/build.gradle:14
DISCO_MIN_GB=10             # estimado: menos que esto es "falta"
DISCO_REC_GB=20             # estimado: menos que esto es "aviso"

ayuda() {
  cat <<'EOF'
Uso: bash scripts/00_verificar_entorno.sh [CARPETA]

Comprueba git, JDK, Go, ANDROID_HOME, SDK, NDK, CMake, adb, utilidades y disco.
No instala nada: al final muestra los comandos sugeridos para lo que falte.

  CARPETA     Donde piensas compilar (por defecto, la carpeta actual).
  -h, --help  Muestra esta ayuda.

Código de salida: 0 = no falta nada, 1 = falta algo, 2 = uso incorrecto.
EOF
}

case "${1:-}" in
  -h|--help) ayuda; exit 0 ;;
  -*) echo "Opción desconocida: $1" >&2; ayuda >&2; exit 2 ;;
esac
CARPETA="${1:-$PWD}"
[ -d "$CARPETA" ] || { echo "No existe la carpeta: $CARPETA" >&2; exit 2; }

n_falta=0
n_aviso=0
sugerencias=()

ok()    { printf '  [OK]    %s\n' "$1"; }
info()  { printf '  [INFO]  %s\n' "$1"; }
aviso() { printf '  [AVISO] %s\n' "$1"; n_aviso=$((n_aviso + 1)); }
falta() {
  printf '  [FALTA] %s\n' "$1"
  n_falta=$((n_falta + 1))
  if [ -n "${2:-}" ]; then sugerencias+=("$2"); fi
}
existe() { command -v "$1" >/dev/null 2>&1; }

# --- Sistema ---------------------------------------------------------------
SISTEMA=otro
case "$(uname -s)" in
  Linux)
    SISTEMA=linux
    if grep -qi microsoft /proc/version 2>/dev/null; then SISTEMA=wsl; fi ;;
  Darwin) SISTEMA=mac ;;
  MINGW*|MSYS*|CYGWIN*) SISTEMA=windows ;;
esac

echo "Sistema"
case "$SISTEMA" in
  wsl)
    ok "WSL ($(. /etc/os-release && echo "$PRETTY_NAME"))"
    case "$(cd "$CARPETA" && pwd -P)" in
      /mnt/*) aviso "Estás en un disco de Windows (/mnt/...). Compila en tu carpeta de Linux (~): es más rápido y conserva los enlaces simbólicos." ;;
    esac ;;
  linux) ok "Linux" ;;
  mac) ok "macOS (los comandos sugeridos son para Ubuntu)" ;;
  windows) falta "Git Bash en Windows: build.sh usa ln -s y /tmp (líneas 12 y 25-27)." "Abre WSL y repite ahí este script:  wsl -d Ubuntu" ;;
  *) aviso "Sistema no reconocido: $(uname -s)" ;;
esac

apt_o() { # $1 = paquete de Ubuntu
  if [ "$SISTEMA" = windows ]; then echo "(en WSL) sudo apt install $1"; else echo "sudo apt install $1"; fi
}

# --- Herramientas ----------------------------------------------------------
echo "Herramientas"
if existe git; then ok "$(git --version)"; else falta "git" "$(apt_o git)"; fi

if existe java; then
  linea_java="$(java -version 2>&1 | head -n 1)"
  mayor_java="$(printf '%s' "$linea_java" | sed -nE 's/.*"([0-9]+).*/\1/p')"
  if [ "$mayor_java" = "$JDK_REQ" ]; then
    ok "JDK $mayor_java"
  else
    aviso "JDK ${mayor_java:-desconocido}: el proyecto se compila con JDK $JDK_REQ."
    sugerencias+=("$(apt_o openjdk-21-jdk)")
  fi
  existe javac || falta "javac (tienes Java, pero no el JDK completo)" "$(apt_o openjdk-21-jdk)"
else
  falta "JDK $JDK_REQ" "$(apt_o openjdk-21-jdk)"
fi

if existe go; then
  ver_go="$(go env GOVERSION 2>/dev/null | sed 's/^go//')"
  if [ "$ver_go" = "$GO_REQ" ]; then
    ok "Go $ver_go"
  else
    aviso "Go ${ver_go:-desconocido}: el proyecto usa $GO_REQ."
  fi
else
  falta "Go $GO_REQ (lo usa build.sh para AirPlay)" "Descarga go$GO_REQ.linux-amd64.tar.gz de https://go.dev/dl/ y sigue https://go.dev/doc/install"
fi

for par in "curl:curl" "unzip:unzip" "make:make" "perl:perl" "patch:patch" "python3:python3"; do
  prog="${par%%:*}"
  if existe "$prog"; then ok "$prog"; else falta "$prog" "$(apt_o "${par##*:}")"; fi
done

# --- Android SDK -----------------------------------------------------------
echo "Android SDK"
sdk="${ANDROID_HOME:-}"
if [ -n "$sdk" ] && [ "$SISTEMA" = windows ] && existe cygpath; then sdk="$(cygpath -u "$sdk")"; fi

if [ -z "$sdk" ]; then
  falta "ANDROID_HOME no está definido (build.sh:6 lo necesita)" "Instala las command-line tools (https://developer.android.com/studio#command-line-tools-only) en ~/Android/Sdk/cmdline-tools/latest y agrega a ~/.bashrc:  export ANDROID_HOME=\$HOME/Android/Sdk"
elif [ ! -d "$sdk" ]; then
  falta "ANDROID_HOME apunta a una carpeta que no existe: $sdk" "Corrige ANDROID_HOME"
else
  ok "ANDROID_HOME=$sdk"
fi

paquetes=()
sdkmanager="$sdk/cmdline-tools/latest/bin/sdkmanager"
if [ -n "$sdk" ] && [ -d "$sdk" ]; then
  if [ "$SISTEMA" != windows ] && [ -f "$sdk/platform-tools/adb.exe" ]; then
    falta "Ese SDK es el de Windows; sus programas .exe no sirven para compilar en Linux" "Instala un SDK de Linux aparte, en ~/Android/Sdk"
  fi
  if [ -f "$sdkmanager" ] || [ -f "$sdkmanager.bat" ]; then ok "sdkmanager"; else falta "cmdline-tools/latest (sdkmanager)" "https://developer.android.com/studio#command-line-tools-only"; fi
  if [ -d "$sdk/licenses" ]; then ok "Licencias del SDK aceptadas (al menos una)"; else aviso "No hay licencias aceptadas: sdkmanager --licenses"; fi
fi

revisar_sdk() { # $1 = descripción, $2 = patrón de ruta, $3 = paquete de sdkmanager
  if [ -n "$sdk" ] && compgen -G "$sdk/$2" >/dev/null; then
    ok "$1"
  else
    falta "$1"
    paquetes+=("\"$3\"")
  fi
}
revisar_sdk "Plataforma Android $SDK_REQ" "platforms/android-$SDK_REQ*/android.jar" "platforms;android-$SDK_REQ.0"
revisar_sdk "Build-tools"                 "build-tools/*/source.properties"          "build-tools;37.0.0"
revisar_sdk "NDK $NDK_REQ"                "ndk/$NDK_REQ/source.properties"           "ndk;$NDK_REQ"
revisar_sdk "CMake $CMAKE_REQ"            "cmake/$CMAKE_REQ/bin/cmake*"              "cmake;$CMAKE_REQ"
if [ "${#paquetes[@]}" -gt 0 ]; then sugerencias+=("sdkmanager --install ${paquetes[*]}"); fi

# --- adb -------------------------------------------------------------------
echo "adb"
ADB=""
if existe adb; then ADB=adb; elif existe adb.exe; then ADB=adb.exe; fi
if [ -n "$ADB" ]; then
  ok "$ADB ($("$ADB" version | sed -n 2p | tr -d '\r'))"
  lista="$(timeout 15 "$ADB" devices 2>/dev/null | tr -d '\r' || true)"
  conectados="$(printf '%s\n' "$lista" | grep -c $'\tdevice$' || true)"
  if [ "$conectados" -gt 0 ]; then ok "Equipos conectados: $conectados"; else info "Ningún equipo conectado (solo hace falta para instalar y medir)"; fi
else
  falta "adb" "$(apt_o adb)"
fi

# --- Recursos --------------------------------------------------------------
echo "Recursos"
revisar_disco() { # $1 = ruta, $2 = etiqueta
  local gb
  gb="$(df -Pk "$1" | awk 'NR==2 {print int($4 / 1048576)}')"
  if [ "$gb" -lt "$DISCO_MIN_GB" ]; then
    falta "$2: $gb GB libres (mínimo estimado: $DISCO_MIN_GB GB)" "Libera espacio en disco"
  elif [ "$gb" -lt "$DISCO_REC_GB" ]; then
    aviso "$2: $gb GB libres (recomendado: $DISCO_REC_GB GB)"
  else
    ok "$2: $gb GB libres"
  fi
}
if [ "$SISTEMA" = wsl ]; then
  # el disco de WSL dice tener mucho espacio, pero vive dentro de C:
  if [ -d /mnt/c ]; then revisar_disco /mnt/c "Disco C: (límite real de WSL)"; fi
else
  revisar_disco "$CARPETA" "Disco"
fi
if [ -r /proc/meminfo ]; then
  info "RAM total: $(awk '/^MemTotal/ {printf "%.1f GB", $2 / 1048576}' /proc/meminfo)"
fi

# --- Resumen ---------------------------------------------------------------
echo
echo "Resumen: faltan $n_falta, avisos $n_aviso."
if [ "${#sugerencias[@]}" -gt 0 ]; then
  echo "Para resolverlo (este script no ejecuta nada de esto):"
  printf '%s\n' "${sugerencias[@]}" | awk '!visto[$0]++ {print "  - " $0}'
fi
if [ "$n_falta" -gt 0 ]; then exit 1; fi
echo "Entorno listo para compilar."
