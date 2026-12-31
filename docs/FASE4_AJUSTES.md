# Fase 4: ajustes, perfiles y pantallas

Rutas relativas a `app/src/main/java/io/github/jqssun/displaymirror/`. Líneas del commit original `9341986`.

## Todos los ajustes

| Ajuste | Qué hace según el código | Valor original | Riesgo | Shizuku | Dónde queda |
|---|---|---|---|---|---|
| Solo duplicar | Muestra la misma pantalla del celular. Apagado y con Shizuku autorizado, crea una pantalla virtual vacía (`job/CreateVirtualDisplay.java:42-44,56-58`) | No | Apagado: la tablet puede verse en negro | No | Lo activan los perfiles; Avanzado |
| Quitar bordes negros | Revisa la imagen una vez cada 300 cuadros y la acerca (`job/LandscapeAutoScaler.java:42-47,72-133`) | No | Puede acercar de más en escenas oscuras | No | Lo activa Películas; Avanzado |
| H.265 | Ofrece H.265 si hay codificador por hardware (`sunshine/SunshineHost.java:129-158`) | Sí | Si la tablet falla, desactivarlo | No | Lo activan los perfiles; Avanzado |
| Girar con el contenido | Gira la imagen dentro del renderizador (`sunshine/ProjectViaSunshine.java:64-68`) | No | Orientación inesperada | No | Los perfiles lo apagan; Avanzado |
| Enviar controles a la pantalla externa | Dirige toque, mouse y control remotos a la pantalla virtual (`sunshine/SunshineState.java:91-99`) | No | Al duplicar, los controles pueden no llegar al juego | No | Los perfiles lo apagan; Avanzado |
| Pantalla virtual de confianza | Crea la pantalla mediante Shizuku (`job/CreateVirtualDisplay.java:60-73`) | Sí | Si falla, usa la captura normal | Sí | Avanzado |
| Opciones de la pantalla virtual | Cambia las banderas de Android al crearla (`job/DisplayFlags.java:100`) | Automáticas | Combinaciones rechazadas | Sí | Avanzado |
| Igualar proporción | Cambia la resolución del celular (`job/CreateVirtualDisplay.java:230-241`) | No | Altera la pantalla del celular hasta detener | Sí | Avanzado |
| Evitar bloqueo automático | Sube a 4 horas el tiempo de espera de la pantalla (`ProjectionService.java:127-141`) | No | Gasta batería; si la app se cierra mal, puede quedar así | Sí | Avanzado |
| Capturar todo el audio | Usa REMOTE_SUBMIX (`job/CaptureAudio.java:46-50`) | No | Si no está disponible, usa la captura normal | Sí, y Android 12 | Avanzado |
| Mostrar el cursor | Dibuja un cursor sobre las otras apps (`sunshine/SunshineCursorOverlay.java:41`) | No | Requiere el permiso para mostrar sobre otras apps | No | Avanzado |
| Nombre del dispositivo | Nombre que aparece en Moonlight (`sunshine/SunshineHost.java:39`) | Mirror-marca-modelo | Ninguno | No | Avanzado |
| Conectar Moonlight automáticamente | Envía una solicitud a una versión modificada de Moonlight (`sunshine/SunshineServer.java:146`) | No | No funciona con Moonlight normal | No | Avanzado |
| Pantalla táctil | Controla la pantalla virtual desde el celular (`MirrorTouchscreenBridge.java`) | n/a | Requiere una transmisión activa | No | Avanzado |
| Administrar pantallas | Abre la app Extend (`MainActivity.java:416-435`) | n/a | Extend solo regresa a la Mirror original | No | Avanzado |
| AirPlay: salida y receptores antiguos | Solo afectan a AirPlay | 1080p a 30 Hz; No | n/a | No | Oculto |
| DisplayLink: salida | Solo afecta a pantallas USB | 1080p a 60 Hz | n/a | No | Oculto |

**El celular no controla** la resolución, los FPS ni el bitrate: los pide Moonlight (`cpp/rtsp.cpp:962-965`). Por eso cada perfil muestra qué elegir en la tablet.

## Perfiles

| | Películas | Juegos (predeterminado) | Ahorro |
|---|---|---|---|
| Solo duplicar | Sí | Sí | Sí |
| H.265 | Sí | Sí | Sí |
| Quitar bordes negros | Sí | No | No |
| Girar con el contenido | No | No | No |
| Controles a la pantalla externa | No | No | No |
| En la tablet: resolución y FPS | 1080p, 60 | 720p, 60 | 720p, 60 |
| En la tablet: bitrate | 20 Mbps | 10 Mbps | 5 Mbps |
| En la tablet: ritmo de cuadros | Equilibrado | Menor latencia | Equilibrado |

- En el celular, Juegos y Ahorro hacen lo mismo. La diferencia está en lo que eliges en la tablet.
- Juegos es el predeterminado porque, sin Shizuku, usa el mismo camino de video que la app original.
- 20 y 10 Mbps son los valores que Moonlight propone para 1080p60 y 720p60 (`PreferenceConfiguration.java:259-340`, commit `ac38957`). Los 5 Mbps son una propuesta mía.
- No recomiendo 30 FPS para ahorrar: el codificador se configura siempre a 60 o más (`cpp/sunshine.cpp:446`).
- Todos son puntos de partida. Falta comprobarlos con las mediciones de la Fase 2.

## Bocetos

```
 INICIO                              AVANZADO
+------------------------------+    +------------------------------+
| (icono) Esperando conexión   |    | Permisos                     |
| En la tablet, abre Moonlight |    |   Shizuku        [Autorizar] |
| y elige "Mirror-samsung..."  |    |   Sobre otras apps           |
| Dirección IP: 192.168.43.1   |    | Ajustes de Sunshine        > |
+------------------------------+    | Duplicar pantalla            |
| ! Falta el micrófono [Abrir] |    |   Solo duplicar         (o ) |
+------------------------------+    |   Igualar proporción    ( o) |
|          [ Iniciar ]         |    | Transmisión                  |
| Perfil                       |    |   ...                        |
| [Películas][Juegos][Ahorro]  |    | [ Restablecer valores ]      |
| Qué cambia en este celular   |    | Acerca de                    |
| Qué elegir en la tablet      |    +------------------------------+
+------------------------------+
| Inicio | Avanzado | Registro |
+------------------------------+
```

## Convivencia con la Mirror original

- `applicationId` propio: `io.github.cantedavid00afk.espejo`. Nombre: Espejo. Los paquetes de Java no cambian porque el código nativo los usa.
- El permiso `TOUCHSCREEN_BRIDGE` ahora depende del `applicationId`. Con el nombre fijo, Android no permitiría instalar las dos apps.
- Las dos usan el puerto 47989: pueden estar instaladas juntas, pero solo una puede transmitir a la vez.
