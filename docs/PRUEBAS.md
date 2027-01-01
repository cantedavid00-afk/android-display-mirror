# Pruebas

## Automáticas

`bash scripts/06_probar_todo.sh` revisa scripts, textos, pruebas unitarias, lint y compilación. En cada cambio, GitHub Actions hace lo mismo y además ejecuta `scripts/07_probar_emulador.sh` en Android 12 y 16.

El emulador no sustituye a los equipos reales: no prueba Moonlight, la red, la latencia ni el calor.

## Manuales

Repite cada prueba en el S10e y en el S22+. Todas están **PENDIENTES** hasta que las hagas.

| # | Prueba | Pasos | Esperado | Real | S10e | S22+ |
|---|---|---|---|---|---|---|
| 1 | Instalación limpia | Instalar y abrir | Pantalla principal en español, perfil Juegos | Pantalla en español, perfil Juegos | PENDIENTE | Bien |
| 2 | Actualización | Instalar encima otro APK con la misma firma | Conserva ajustes y emparejamiento | Conservó ajustes y emparejamiento | PENDIENTE | Bien |
| 3 | Permisos aceptados | Aceptar micrófono y captura | "Esperando conexión" | "Esperando conexión" | PENDIENTE | Bien |
| 4 | Permisos rechazados | Rechazar micrófono; luego rechazar la captura | Aviso de micrófono; se puede volver a tocar Transmitir este celular | | PENDIENTE | PENDIENTE |
| 5 | PIN correcto | Escribir el PIN de Moonlight | Queda emparejada | Emparejó a la primera | PENDIENTE | Bien |
| 6 | PIN incorrecto | Escribir 3 dígitos; luego 4 equivocados | Muestra el error; Moonlight rechaza y permite reintentar | | PENDIENTE | PENDIENTE |
| 7 | Video y audio, 10 min | Reproducir un video en 1080p60 | Sin cortes, audio sincronizado | 1080p60 y 720p60, 10 min cada uno: unos 60 FPS y 0 % perdidos. El audio llega a la tablet; falta oír si va sincronizado | PENDIENTE | Parcial |
| 8 | Video y audio, 60 min | Igual, midiendo con `04_medir.sh --minutos 60` | Sin cortes ni calor excesivo | | PENDIENTE | PENDIENTE |
| 9 | Girar y cambiar de app | Girar el celular y abrir otra app | La transmisión sigue | Siguió al girar y al abrir la galería y el video | PENDIENTE | Bien |
| 10 | Bloquear y desbloquear | Bloquear 10 s y desbloquear | Sigue, o Espejo avisa que la captura se detuvo | | PENDIENTE | PENDIENTE |
| 11 | Cortar el hotspot | Apagarlo 20 s y encenderlo | Se puede volver a conectar | | PENDIENTE | PENDIENTE |
| 12 | Hotspot sin datos | Apagar los datos móviles | Conecta igual | | PENDIENTE | PENDIENTE |
| 13 | Control Bluetooth | Conectarlo al celular y jugar 10 min | Responde sin cortes | | PENDIENTE | PENDIENTE |
| 14 | Contenido protegido | Abrir una app de streaming | Puede verse negro; la app no se cierra | | PENDIENTE | PENDIENTE |
| 15 | Iniciar y detener 30 veces | Repetir y medir la memoria | No crece. La app se reinicia al detener | | PENDIENTE | PENDIENTE |
| 16 | Perfiles | Conectar con cada uno | Películas quita bordes; los otros no | Películas quita bordes y Juegos no; falta Ahorro | PENDIENTE | Parcial |
| 17 | Convivencia | Tener instaladas Mirror y Espejo | Ambas abren; solo una transmite a la vez | Las dos instaladas y usadas por turnos | PENDIENTE | Bien |

### App única (rama `app-unica`)

| # | Prueba | Pasos | Esperado | Real | Estado |
|---|---|---|---|---|---|
| 18 | Mismo APK en los dos | Instalar y conectar con "Ver otro celular" | Encuentra el celular, empareja y se ve | S22+ y tablet: lo encontró sola, emparejó con PIN y se vio | Bien con S22+; S10e PENDIENTE |
| 19 | Perfil en la tablet | Elegir Películas y conectar | Las estadísticas muestran 1080p | Con Juegos en 1080p muestran 1920x1080; falta con Películas | Parcial |
| 20 | Contra Moonlight oficial | Medir 720p60 y 1080p60 con cada cliente | Misma latencia y FPS | S22+ a 1080p60: mismo retraso y FPS (tabla de abajo); falta 720p60 | Parcial |
| 21 | Toque y control en la tablet | Tocar la imagen y usar un control | Igual que en Moonlight oficial | | PENDIENTE |
| 22 | 30 FPS | Pedir 30 FPS en Juegos | Llegan unos 30 | Con la tablet como emisora: 30 pedidos, 29.7 a 30.3 recibidos; 60 pedidos, 55 a 59 recibidos | Bien en la tablet; S22+ PENDIENTE |
| 23 | Conectar tarde | Transmitir y conectar la tablet pasados 5 minutos | Conecta sin cerrarse | 5 min 37 s en el S22+, sin cierre | Bien |
| 24 | Nitidez | Comparar la misma imagen a 720p y 1080p | 1080p se ve mejor | Detalle conservado: 83 % a 720p y 94 % a 1080p | Bien |
| 25 | Cambio de red | Apagar y encender el Wi-Fi del celular mientras transmite | La tablet lo vuelve a encontrar | El S22+ volvió a anunciarse con su dirección; falta verlo en la tablet | Parcial |
| 26 | No tapar el juego | Conectar con otra app abierta en el celular | Espejo no se abre encima | El S22+ se quedó en la galería | Bien |

## Comparación con la línea base

S22+ como emisor y Galaxy Tab A9+ como visor, 1080p a 60 FPS, 20 Mbps, H.265, mismo video y misma red de 5 GHz. La original se vio con Moonlight 12.2 y Espejo con su propio visor. Se midió el 31 de diciembre de 2026: un bloque de 5 minutos de la original y dos de Espejo.

| Medida (mediana y peor caso) | Original | Espejo |
|---|---|---|
| Retraso de pantalla a pantalla (ms) | 61 (70) | 61 (72) |
| FPS recibidos | 59.8 (58.9) | 59.8 (58.2) |
| Cuadros perdidos (%) | 0 (0) | 0 (0) |
| Red (ms) | 5 (7) | 5 (8) |
| Decodificación (ms) | 6.9 (7.9) | 9.1 en un bloque y 14.8 en el otro |
| Procesador del celular (% de un núcleo) | 86 (93) | 86 (93) |
| Memoria en el celular (MB) | 112 (114) | 102 (105) |
| Cierres | 0 | 0 |

El tiempo de decodificación de Espejo cambió de una conexión a otra, pero el retraso total fue de 61 ms en los dos bloques.

**PENDIENTE:** el segundo bloque de la original a 1080p60 y los cuatro a 720p60. El S22+ se desconectó antes de hacerlos.
