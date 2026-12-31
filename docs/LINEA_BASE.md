# Línea base (Fase 2)

Aquí solo van datos medidos en mis equipos o sacados de los registros. **Todavía no hay ninguna medición: todo está PENDIENTE DE PRUEBA.**

APK de referencia: Mirror original 0.0.36 (commit `9341986`), debug, compilado en GitHub Actions.
SHA-256: `a3158ca468446bb0c52b3d06830c1d9094795ae0b08fbeb159105a74943233e1`

## Cómo medir

1. Instala el original: `bash scripts/03_instalar.sh logs/mirror-original-debug.apk`
2. Conecta el celular y la tablet a la misma red de 5 GHz.
3. En Moonlight, elige la resolución y 60 FPS, y activa las estadísticas en pantalla.
4. Inicia un video y ejecuta: `bash scripts/04_medir.sh --minutos 10 s22_720p60`
5. Al terminar, anota las estadísticas de Moonlight en la tabla.
6. Repite con 1080p60 y con el otro celular.

## Resultados

| Equipo | Modo | Red (ms) | Decodificación (ms) | Fotogramas perdidos (%) | Memoria inicial y final (MB) | Estado térmico máx. | Estado |
|---|---|---|---|---|---|---|---|
| S22+ | 720p60 | | | | | | PENDIENTE |
| S22+ | 1080p60 | | | | | | PENDIENTE |
| S10e | 720p60 | | | | | | PENDIENTE |
| S10e | 1080p60 | | | | | | PENDIENTE |

## Latencia total

1. Abre un cronómetro con centésimas en el celular host.
2. Pon el celular y la tablet juntos y graba ambas pantallas en cámara lenta con otro equipo.
3. En 20 momentos distintos del video, resta la hora de la tablet a la del celular.
4. Escribe los 20 valores, en milisegundos:

| Equipo | 20 muestras (ms) | Mediana | Peor caso | Estado |
|---|---|---|---|---|
| S22+ a 1080p60 | | | | PENDIENTE |
| S10e a 1080p60 | | | | PENDIENTE |

La precisión depende de la cámara: a 240 FPS, cada fotograma equivale a unos 4 ms. La pantalla y el cronómetro agregan su propio margen.
