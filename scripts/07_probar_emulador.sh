#!/usr/bin/env bash
# Fase 5: prueba la app en un emulador ya encendido: pantallas, servidor y arranques repetidos.
set -euo pipefail

ayuda() {
  cat <<'AYUDA'
Uso: bash scripts/07_probar_emulador.sh [APK] [CARPETA]

Instala el APK en el emulador, abre la app en español, inicia el servidor,
comprueba que responda en el puerto 47989 y guarda capturas en CARPETA.
Solo acepta emuladores: nunca toca un celular real.

  APK         Por defecto, app/build/outputs/apk/debug/app-debug.apk
  CARPETA     Por defecto, logs/emulador
  -h, --help  Muestra esta ayuda.

No mide latencia ni prueba Moonlight: eso se hace con los equipos reales.
AYUDA
}

case "${1:-}" in -h|--help) ayuda; exit 0 ;; -*) echo "Opción desconocida: $1" >&2; ayuda >&2; exit 2 ;; esac
cd "$(dirname "${BASH_SOURCE[0]}")/.."
APK="${1:-app/build/outputs/apk/debug/app-debug.apk}"
DIR="${2:-logs/emulador}"
APP=io.github.cantedavid00afk.espejo
ACT="$APP/io.github.jqssun.displaymirror.MainActivity"
[ -f "$APK" ] || { echo "No existe $APK" >&2; exit 1; }
adb shell getprop ro.kernel.qemu ro.boot.qemu >/dev/null 2>&1 || { echo "No hay ningún equipo conectado" >&2; exit 1; }
[ "$(adb shell getprop ro.boot.qemu | tr -d '\r')" = 1 ] || { echo "Esto no es un emulador: me detengo." >&2; exit 1; }
mkdir -p "$DIR"

fallas=0
bien() { echo "PASA:  $1"; }
mal() { echo "FALLA: $1"; fallas=$((fallas + 1)); }
foto() { adb exec-out screencap -p > "$DIR/$1.png"; }
arbol() { adb shell uiautomator dump /sdcard/v.xml >/dev/null 2>&1 || true; adb exec-out cat /sdcard/v.xml 2>/dev/null || true; }
hay() { # espera hasta 25 s a que aparezca un texto
  local i
  for i in $(seq 1 12); do
    if arbol | grep -qF -- "$1"; then return 0; fi
    sleep 1
  done
  return 1
}
tocar() { # toca el centro del primer elemento con ese texto, descripción o id
  local xy
  xy="$(arbol | python3 -c '
import re, sys
import xml.etree.ElementTree as ET
q, x = sys.argv[1].lower(), sys.stdin.read()
x = x[x.find("<?xml"):x.rfind(">") + 1]
for n in ET.fromstring(x.encode()).iter("node"):
    if q in (n.get("text", "").lower(), n.get("content-desc", "").lower(), n.get("resource-id", "").split("/")[-1].lower()):
        a, b, c, d = map(int, re.findall(r"\d+", n.get("bounds")))
        print((a + c) // 2, (b + d) // 2)
        break
' "$1")"
  [ -n "$xy" ] || { echo "       no encontré «$1»"; return 1; }
  # shellcheck disable=SC2086
  adb shell input tap $xy
}
revisa() { if hay "$2"; then bien "$1"; else mal "$1 (falta «$2»)"; foto "falla_$fallas"; fi; }

echo "Android $(adb shell getprop ro.build.version.release | tr -d '\r')"
adb uninstall "$APP" >/dev/null 2>&1 || true
adb install -g "$APK" >/dev/null && bien "instalación limpia"
adb install -r -g "$APK" >/dev/null && bien "actualización sobre la misma versión"
adb logcat -c
adb shell am start -W -n "$ACT" >/dev/null

revisa "pantalla principal en español" "¿Qué quieres hacer?"
revisa "perfil Juegos al abrir por primera vez" "games_720_btn"
foto 1_inicio
tocar "Películas" && revisa "perfil Películas" "acerca la imagen para quitar los bordes negros"
tocar "Ahorro" && revisa "perfil Ahorro" "Bitrate: 5 Mbps"
tocar "Avanzado" && revisa "pantalla Avanzado" "Solo duplicar"
foto 2_avanzado
tocar "mirror_only_checkbox" && sleep 1
tocar "Inicio" && revisa "cambio a mano deja el perfil personalizado" "Personalizado"
tocar "Juegos" && revisa "volver a un perfil" "games_720_btn"
tocar "Avanzado" && sleep 2
if arbol | grep -oE '<node[^>]*mirror_only_checkbox[^>]*' | grep -q 'checked="true"'; then
  bien "el perfil actualiza el interruptor de Avanzado"
else
  mal "el perfil no actualizó el interruptor de Avanzado"
fi
tocar "Registro" && sleep 1 && foto 3_registro
tocar "Inicio" && sleep 1

adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1
revisa "girar la pantalla" "Dirección IP"
foto 4_horizontal
adb shell settings put system user_rotation 0
sleep 2

conceder() { # acepta el permiso de captura, que cambia según la versión de Android
  local t
  for t in button1 "Start now" "Iniciar ahora" "Share screen" "Compartir pantalla"; do
    if tocar "$t" >/dev/null; then return 0; fi
  done
  return 1
}
responde() {
  local i
  for i in $(seq 1 10); do
    if curl -s -m 3 http://127.0.0.1:47989/serverinfo > "$DIR/serverinfo.xml" && grep -q '<hostname>' "$DIR/serverinfo.xml"; then return 0; fi
    sleep 1
  done
  return 1
}
adb forward tcp:47989 tcp:47989 >/dev/null
tocar "Transmitir este celular" && sleep 3
foto 5_permiso
conceder || echo "       no encontré el botón del permiso de captura"
revisa "servidor iniciado" "Esperando conexión"
foto 6_esperando
if responde; then bien "Sunshine responde en el puerto 47989"; else mal "Sunshine no respondió"; fi

# Android 14 o más nuevo: sin esto, la captura caduca si nadie se conecta en 5 minutos
if [ "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" -ge 34 ]; then
  if adb shell dumpsys display > "$DIR/display.txt" && grep -q "$APP.*,Sunshine," "$DIR/display.txt"; then bien "reserva la captura al iniciar"; else mal "no reservó la captura al iniciar"; fi
fi

# al volver el Wi-Fi, la app debe anunciar otra vez su dirección para que la tablet la encuentre
anuncios() { adb logcat -d -s SunshineHost | grep -c 'JmDNS service registered' || true; }
antes="$(anuncios)"
adb shell svc wifi disable && sleep 12
adb shell svc wifi enable
for _ in $(seq 1 15); do
  if [ "$(anuncios)" -gt "$antes" ]; then break; fi
  sleep 2
done
if [ "$(anuncios)" -gt "$antes" ]; then bien "se anuncia de nuevo al cambiar de red"; else mal "no se anunció de nuevo al cambiar de red"; fi
if responde; then bien "sigue activo tras cambiar de red"; else mal "dejó de responder tras cambiar de red"; fi

adb shell input keyevent KEYCODE_HOME && sleep 2
if responde; then bien "sigue activo al cambiar de app"; else mal "dejó de responder al cambiar de app"; fi
adb shell am start -W -n "$ACT" >/dev/null

adb shell input keyevent KEYCODE_SLEEP && sleep 3
adb shell input keyevent KEYCODE_WAKEUP && adb shell wm dismiss-keyguard && sleep 2
adb shell am start -W -n "$ACT" >/dev/null
sleep 2
foto 7_tras_bloqueo
if ! hay "Detener"; then mal "el servidor no estaba activo al bloquear"
elif arbol | grep -q "La captura se detuvo"; then echo "NOTA:  Android cortó la captura al bloquear y la app avisó"; else echo "NOTA:  la captura siguió activa al bloquear"; fi

for n in 1 2 3; do
  tocar "Detener" || true
  revisa "detener ($n)" "¿Qué quieres hacer?"
  tocar "Transmitir este celular" && sleep 3
  conceder || true
  revisa "volver a iniciar ($n)" "Esperando conexión"
  echo "       memoria: $(adb shell dumpsys meminfo "$APP" | awk '/TOTAL PSS:/ {print $3; exit} /^ *TOTAL +[0-9]/ {print $2; exit}') KB"
done
tocar "Detener" || true
revisa "detener (final)" "¿Qué quieres hacer?"

# el mismo APK como cliente, en su propio proceso
tocar "Películas" && sleep 1
tocar "Ver otro celular" && sleep 4
revisa "ver otro celular" "Buscando equipos en tu red"
foto 9_ver_otro_celular
if [ -n "$(adb shell pidof "$APP:cliente" | tr -d '\r')" ]; then bien "el cliente usa su propio proceso"; else mal "el cliente no usa su propio proceso"; fi
if tocar "settingsButton"; then
  revisa "ajustes del cliente en español" "Tasa de cuadros"
  foto 10_ajustes_cliente
  tocar "Resolución" && sleep 2
  if arbol | grep -oE '<node[^>]*text="1080p"[^>]*' | grep -q 'checked="true"'; then bien "el perfil Películas pide 1080p"; else mal "el perfil Películas no pidió 1080p"; foto "falla_$fallas"; fi
  adb shell input keyevent KEYCODE_BACK && sleep 1
  adb shell input keyevent KEYCODE_BACK && sleep 1
fi
adb shell input keyevent KEYCODE_BACK && sleep 2
revisa "volver del cliente a Inicio" "¿Qué quieres hacer?"
tocar "Juegos" || true

# opciones del perfil Juegos
subir() { adb shell input swipe 300 1200 300 400 300 && sleep 1; }
bajar() { adb shell input swipe 300 500 300 1300 300 && sleep 1; }
subir
foto 11_opciones_juegos
if tocar "1080p" && tocar "30 FPS" && tocar "20 Mbps" && sleep 1; then
  foto 12_juegos_1080p
  bajar
  tocar "Ver otro celular" && sleep 4
  tocar "settingsButton" && sleep 2
  tocar "Tasa de cuadros" && sleep 2
  if arbol | grep -oE '<node[^>]*text="30 FPS"[^>]*' | grep -q 'checked="true"'; then bien "Juegos pide los FPS elegidos"; else mal "Juegos no pidió los FPS elegidos"; foto "falla_$fallas"; fi
  adb shell input keyevent KEYCODE_BACK && sleep 1
  tocar "Resolución" && sleep 2
  if arbol | grep -oE '<node[^>]*text="1080p"[^>]*' | grep -q 'checked="true"'; then bien "Juegos pide la resolución elegida"; else mal "Juegos no pidió la resolución elegida"; foto "falla_$fallas"; fi
  for _ in 1 2 3; do adb shell input keyevent KEYCODE_BACK && sleep 1; done
  revisa "volver a Inicio desde Juegos" "¿Qué quieres hacer?"
else
  mal "no aparecieron las opciones de Juegos"
  bajar
fi

# otra app ocupa el puerto 47989 (BB75 en hexadecimal)
adb shell "nc -l -p 47989" < /dev/null > /dev/null 2>&1 &
sleep 2
if adb shell cat /proc/net/tcp /proc/net/tcp6 | grep -q ':BB75 [0:]* 0A'; then
  tocar "Transmitir este celular" && sleep 3
  conceder || true
  revisa "avisa si el puerto está ocupado" "No se pudo iniciar"
  foto 8_puerto_ocupado
  adb shell pkill -f "'nc -l -p 47989'" || true
  tocar "Detener" || true
  revisa "detener tras el puerto ocupado" "¿Qué quieres hacer?"
  tocar "Transmitir este celular" && sleep 3
  conceder || true
  if hay "Esperando conexión" && responde; then bien "inicia al liberarse el puerto"; else mal "no inició al liberarse el puerto"; fi
  tocar "Detener" || true
else
  mal "no pude ocupar el puerto para la prueba"
fi

adb logcat -d > "$DIR/logcat.txt"
if grep -A3 'FATAL EXCEPTION' "$DIR/logcat.txt" | grep -q "$APP" || grep -qF ">>> $APP" "$DIR/logcat.txt"; then
  mal "la app se cerró por un error"
  grep -A12 'FATAL EXCEPTION' "$DIR/logcat.txt" | head -40 || true
  grep -F -A25 ">>> $APP" "$DIR/logcat.txt" | head -60 || true
else
  bien "sin cierres inesperados"
fi
echo "Fallas: $fallas. Capturas en $DIR"
[ "$fallas" -eq 0 ]
