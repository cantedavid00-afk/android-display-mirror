# Línea base (Fase 2)

Aquí solo van datos medidos en mis equipos o sacados de los registros. **Hay mediciones parciales del 31 de diciembre de 2026; lo demás está PENDIENTE DE PRUEBA.**

APK de referencia, Mirror original 0.0.36:
- **S22+:** versión oficial publicada por jqssun (`app-release.apk`). SHA-256: `9972da0d38ccafde87774a158559cf38dc0535f39d1802461ccbe95a1c884b92`
- **S10e:** commit `9341986`, debug, compilado en GitHub Actions. SHA-256: `a3158ca468446bb0c52b3d06830c1d9094795ae0b08fbeb159105a74943233e1`. Su código nativo no está optimizado, así que el uso de procesador no se puede comparar con el de una versión final.

En la tablet (Galaxy Tab A9+) se usó Moonlight 12.2, con H.265 y la menor latencia posible. A 1080p se pidieron 20 Mbps y a 720p, 10 Mbps. El celular reprodujo el mismo video de prueba a 60 FPS, en la red Wi-Fi de 5 GHz.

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
| S22+ | 1080p60 | 5 (peor 7) | 6.9 (peor 7.9) | 0 | 98 y 114 | 0 | Parcial: 5 min |
| S10e | 720p60 | 4 (peor 6) | 9.6 (peor 10) | 0 | Sin dato | Sin dato | Parcial: 4 min |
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

### Medido por programa, sin cámara

Se graban las dos pantallas a la vez, se empareja cada cuadro por su contenido y se comparan sus horas, después de corregir la diferencia entre los relojes. El margen es de unos 3 ms. No incluye lo que tarda cada pantalla en mostrar la imagen, así que no sustituye la prueba con cámara.

| Equipo | Cuadros | Mediana (ms) | 95 % (ms) | Peor caso (ms) |
|---|---|---|---|---|
| S22+ a 1080p60 | 364 | 61 | 66 | 70 |

### Precisión con cámara

La precisión depende de la cámara: a 240 FPS, cada fotograma equivale a unos 4 ms. La pantalla y el cronómetro agregan su propio margen.
