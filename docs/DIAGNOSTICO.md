# Diagnóstico (Fase 0)

Basado en leer el código del commit `9341986`. Nada de esto se ha probado todavía en un equipo real.

Rutas cortas: `java/` es `app/src/main/java/io/github/jqssun/displaymirror/`, `cpp/` es `app/src/main/cpp/` y `res/` es `app/src/main/res/`.

## Cómo viaja la imagen

1. Se toca Iniciar: `MainActivity.startSunshine()` pide el permiso de captura y arranca `ProjectionService`.
2. `SunshineHost.start()` prepara el certificado, anuncia el equipo en la red y arranca el servidor nativo (puerto 47989).
3. Moonlight se conecta y pide resolución, FPS y bitrate (`cpp/rtsp.cpp:962-965`).
4. `cpp/sunshine.cpp:443-575` crea el codificador con esos valores y llama a `SunshineServer.createVirtualDisplay()`.
5. `ProjectViaSunshine` inicia el audio y crea la pantalla virtual.
6. `StreamRenderer` copia cada fotograma con la GPU hacia el codificador, y `cpp/stream.cpp` lo envía a la tablet.

## Mapa del código

| Parte | Archivos | ¿La tocaríamos? |
|---|---|---|
| Pantallas | `java/MainActivity`, `OverviewFragment`, `SettingsFragment`, `sunshine/SunshineFragment`, `res/layout/`, `res/navigation/` | Sí, Fase 4 |
| Textos | `res/values/strings.xml` y 2 textos fijos: `airplay/AirPlayFragment.java:112`, `ProjectionService.java:149` | Sí, Fase 3 |
| Ajustes | `java/Pref.java` | Sí, Fase 4 |
| Sesión y servicio | `java/State`, `ProjectionService`, `job/ExitAll`, `sunshine/SunshineState` | Solo si apruebas corregir los riesgos 3, 4 y 5 |
| Video y audio en Java | `job/CreateVirtualDisplay`, `job/StreamRenderer`, `job/CaptureAudio`, `sunshine/SunshineAudio` | No, salvo el riesgo 2 con tu permiso |
| Servidor nativo | `cpp/` (Sunshine) y submódulos | No |
| Shizuku | `java/shizuku/`, `hidden-api-stub/` | Solo el nombre del paquete |
| AirPlay y DisplayLink | `java/airplay/`, `doubletake/`, `java/displaylink/`, `com/displaylink/` | Solo ocultar |

## Qué controla cada lado

| Parámetro | Quién manda | Evidencia |
|---|---|---|
| Resolución, FPS y bitrate | Moonlight, en la tablet | `cpp/rtsp.cpp:962-965` |
| Bitrate final | El host descuenta 20 % de corrección de errores, el audio y hasta 500 Kbps | `cpp/config.cpp:525`, `cpp/rtsp.cpp:1015-1038` |
| Permitir H.265 | El host lo ofrece y Moonlight elige | `java/sunshine/SunshineHost.java:129-136` |
| Duplicar o extender, girar, recortar bordes, audio global | El host | `java/Pref.java` |

**Los perfiles Películas, Juegos y Ahorro cambiarán poco en el host.** Su valor real será decirte qué elegir en la tablet.

**Pedir 30 FPS quizá no ahorre batería.** El codificador se configura siempre para 60 o más (`cpp/sunshine.cpp:446`) y no encontré un límite de fotogramas en esa ruta. Hay que medirlo antes de basar en ello el perfil Ahorro.

## Riesgos

### Afectan tu uso directamente

| # | Riesgo | Evidencia | Propuesta |
|---|---|---|---|
| 1 | **Con Shizuku autorizado, la tablet no duplica tu celular por defecto.** Crea una pantalla vacía que pide la app Extend. Sin Shizuku sí duplica. | `CreateVirtualDisplay.java:42-44,56-58`, `Pref.java:48,53` | Activar "Solo duplicar" en todos los perfiles |
| 2 | **Si se rechaza el permiso de micrófono, tampoco hay video** cuando el audio va a la tablet. | `SunshineAudio.java:107-115`, `ProjectViaSunshine.java:60-62` | Explicar el permiso antes de pedirlo; opcional: seguir sin audio |
| 3 | **Al bloquear el celular (Android 15 QPR1 o posterior) se corta la imagen** y la app solo lo anota en el registro. | `ProjectionService.java:78-81`, `MainActivity.java:103-106` | Avisar en pantalla y detener de forma ordenada |
| 4 | **Al desconectarse la última tablet, la app se cierra por completo** y trata de abrirse sola. Android puede impedirlo si está en segundo plano. Hay que iniciar y dar permiso otra vez. | `SunshineServer.java:82-105`, `ExitAll.java:34-52` | Medirlo primero; cambiarlo es delicado |
| 5 | **La IP puede no aparecer con hotspot**: solo se muestran direcciones `192.168`. Tampoco se anunciaría el equipo, aunque el servidor sí escucha en todas. | `SunshineHost.java:89-126`, `cpp/network.cpp:108-111` | Mostrar también `172.16/12` y `10/8` |
| 6 | Un PIN de menos de 4 dígitos cierra la ventana sin mostrar el error. | `PinDialog.java:43-52` | Corrección pequeña |

### Afectan la convivencia con la app original

| # | Riesgo | Evidencia | Propuesta |
|---|---|---|---|
| 7 | **Cambiar solo el applicationId no basta.** Ambas apps declaran el mismo permiso propio, y Android rechaza la segunda si está firmada con otra llave. | `AndroidManifest.xml:21-24,72,102` | Derivar el permiso de `${applicationId}` |
| 8 | Hay nombres de paquete escritos a mano; seguirían apuntando a la app original. | `State.java:93-95`, `UserService.java:223-224`, `MirrorTouchscreenBridge.java:16-18` | Usar `BuildConfig.APPLICATION_ID` |
| 9 | Las dos apps no pueden transmitir a la vez: usan el mismo puerto. | `cpp/config.cpp:578` | Documentarlo |

El `namespace` y los paquetes Java no se deben renombrar: el código nativo busca esas clases por nombre.

### Afectan la compilación

| # | Riesgo | Propuesta |
|---|---|---|
| 10 | Compilar ocupa mucho disco. En WSL, los archivos se guardan dentro del disco de Windows. | Revisar el espacio con el script 00 o compilar en GitHub |
| 11 | Se compilan OpenSSL y Boost para 3 arquitecturas, y WSL usa solo una parte de la RAM. | Si falta memoria, reducir tareas en paralelo |
| 12 | El SDK de Windows no sirve en WSL. Solo comprimidos, NDK, CMake, plataforma y build-tools suman unos 830 MB. | SDK de Linux aparte |
| 13 | La descarga de OpenSSL depende de un servidor de terceros. | Reintentar; no sustituir sin avisar |

### Rendimiento: observaciones sin tocar nada

- Cada fotograma codificado se copia hacia Java para AirPlay aunque no se use (`cpp/sunshine.cpp:655,665`, `cpp/airplay_bridge.cpp:29-51`). Evitarlo exige tocar código nativo, así que necesitaría tu aprobación. No sé cuánto cuesta hasta medirlo.
- La prioridad alta de los hilos nativos no está implementada (`cpp/platform/common.cpp:6-8`).
- La app no pide a Android mantener el Wi-Fi en modo de alto rendimiento. Se podría probar desde Java.
- "Quitar bordes negros" lee píxeles de la GPU (`LandscapeAutoScaler.java:80-84`). Conviene dejarlo apagado para jugar.

## Notas para las pruebas

- **Iniciar y detener 30 veces:** detener termina el proceso, así que la memoria siempre empieza de cero. Conviene medir también conexiones repetidas y sesiones largas.
- **Control Bluetooth en el host:** no pasa por Mirror; llega directo al juego. Un control conectado a la tablet sí necesitaría Shizuku.
- **Audio en el celular:** se silencia mientras se transmite, salvo que Moonlight pida reproducirlo también en el host (`SunshineAudio.java:48-53`).
- **Android 17:** aparece un permiso de red local. Si se rechaza, el servidor no arranca (`MainActivity.java:325-334`).
