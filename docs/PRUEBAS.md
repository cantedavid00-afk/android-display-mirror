# Pruebas

## Automáticas

`bash scripts/06_probar_todo.sh` revisa scripts, textos, pruebas unitarias, lint y compilación. En cada cambio, GitHub Actions hace lo mismo y además ejecuta `scripts/07_probar_emulador.sh` en Android 12 y 16.

El emulador no sustituye a los equipos reales: no prueba Moonlight, la red, la latencia ni el calor.

## Manuales

Repite cada prueba en el S10e y en el S22+. Todas están **PENDIENTES** hasta que las hagas.

| # | Prueba | Pasos | Esperado | Real | S10e | S22+ |
|---|---|---|---|---|---|---|
| 1 | Instalación limpia | Instalar y abrir | Pantalla principal en español, perfil Juegos | | PENDIENTE | PENDIENTE |
| 2 | Actualización | Instalar encima otro APK con la misma firma | Conserva ajustes y emparejamiento | | PENDIENTE | PENDIENTE |
| 3 | Permisos aceptados | Aceptar micrófono y captura | "Esperando conexión" | | PENDIENTE | PENDIENTE |
| 4 | Permisos rechazados | Rechazar micrófono; luego rechazar la captura | Aviso de micrófono; se puede volver a tocar Transmitir este celular | | PENDIENTE | PENDIENTE |
| 5 | PIN correcto | Escribir el PIN de Moonlight | Queda emparejada | | PENDIENTE | PENDIENTE |
| 6 | PIN incorrecto | Escribir 3 dígitos; luego 4 equivocados | Muestra el error; Moonlight rechaza y permite reintentar | | PENDIENTE | PENDIENTE |
| 7 | Video y audio, 10 min | Reproducir un video en 1080p60 | Sin cortes, audio sincronizado | | PENDIENTE | PENDIENTE |
| 8 | Video y audio, 60 min | Igual, midiendo con `04_medir.sh --minutos 60` | Sin cortes ni calor excesivo | | PENDIENTE | PENDIENTE |
| 9 | Girar y cambiar de app | Girar el celular y abrir otra app | La transmisión sigue | | PENDIENTE | PENDIENTE |
| 10 | Bloquear y desbloquear | Bloquear 10 s y desbloquear | Sigue, o Espejo avisa que la captura se detuvo | | PENDIENTE | PENDIENTE |
| 11 | Cortar el hotspot | Apagarlo 20 s y encenderlo | Se puede volver a conectar | | PENDIENTE | PENDIENTE |
| 12 | Hotspot sin datos | Apagar los datos móviles | Conecta igual | | PENDIENTE | PENDIENTE |
| 13 | Control Bluetooth | Conectarlo al celular y jugar 10 min | Responde sin cortes | | PENDIENTE | PENDIENTE |
| 14 | Contenido protegido | Abrir una app de streaming | Puede verse negro; la app no se cierra | | PENDIENTE | PENDIENTE |
| 15 | Iniciar y detener 30 veces | Repetir y medir la memoria | No crece. La app se reinicia al detener | | PENDIENTE | PENDIENTE |
| 16 | Perfiles | Conectar con cada uno | Películas quita bordes; los otros no | | PENDIENTE | PENDIENTE |
| 17 | Convivencia | Tener instaladas Mirror y Espejo | Ambas abren; solo una transmite a la vez | | PENDIENTE | PENDIENTE |

### App única (rama `app-unica`)

| # | Prueba | Pasos | Esperado | Real | S10e y Tab A9+ |
|---|---|---|---|---|---|
| 18 | Mismo APK en los dos | Instalar y conectar con "Ver otro celular" | Encuentra el celular, empareja y se ve | | PENDIENTE |
| 19 | Perfil en la tablet | Elegir Películas y conectar | Las estadísticas muestran 1080p | | PENDIENTE |
| 20 | Contra Moonlight oficial | Medir 720p60 y 1080p60 con cada cliente | Misma latencia y FPS | | PENDIENTE |
| 21 | Toque y control en la tablet | Tocar la imagen y usar un control | Igual que en Moonlight oficial | | PENDIENTE |

## Comparación con la línea base

Pendiente: requiere las mediciones de `docs/LINEA_BASE.md` con la app original y con Espejo, en las mismas condiciones.
