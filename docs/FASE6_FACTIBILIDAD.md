# Fase 6: ¿una sola APK con host y cliente?

> **Actualización del 31 de diciembre de 2026:** se aprobó la opción C y está en la rama `app-unica`. Se compila con NDK 27 y AGP 9.4.1, sin cambiar las versiones del host. Falta probarla en los equipos.

Solo es un estudio: no se programó nada. Versiones comparadas: Mirror 0.0.36 (`9341986`) y moonlight-android 12.2 (`ac38957`).

## Conclusión

**Es viable, pero no lo recomiendo todavía.** Las licencias son compatibles y no encontré un impedimento técnico definitivo. El costo está en mantener dos proyectos unidos y en repetir todas las pruebas.

Una sola APK no reduce la latencia ni mejora la imagen: solo evita instalar una segunda app en la tablet. Conviene terminar primero las mediciones de la Fase 2 con las dos apps separadas.

## Qué choca y cómo se resuelve

| Tema | Lo que encontré | Solución | Dificultad |
|---|---|---|---|
| Bibliotecas nativas | `libsunshine.so` y `libmoonlight-core.so` (arm64) exportan 86 símbolos con el mismo nombre; 70 son de ENet. Ninguna depende de la otra | Mantener dos `.so` separados y cargar cada uno en su propio proceso | Media; hay que comprobarlo en equipos reales |
| moonlight-common-c duplicado | El host usa `7b026e7` y el cliente `b926036`. Su README exige la versión de ENet que incluye y advierte que no es compatible con otras | No unificarlas: cada parte conserva la suya | Baja, si no se mezclan |
| OpenSSL | El host usa `libssl.so` y `libcrypto.so`; el cliente lo lleva integrado y no exporta sus símbolos | Ninguna | Baja |
| Compilación nativa | El host usa CMake con NDK 27; el cliente, ndk-build con NDK 30 | Poner el cliente en su propio módulo de Gradle | Media |
| Versiones de Gradle | Host: Gradle 9.8.1 y AGP 9.4.1. Cliente: 9.9.4 y 9.5.3 | Unificar en una versión y volver a probar el host | Media |
| Módulo de biblioteca | El cliente es una aplicación. `PosterContentProvider.java:21` usa `BuildConfig.APPLICATION_ID`, que no existe en una biblioteca | Convertirlo y corregir ese archivo | Media |
| Recursos | Coinciden 4 nombres: `AppTheme`, `ic_launcher`, `ic_launcher_background` e `ic_settings` | Renombrar los del cliente; si no, sus pantallas tomarían el tema del host | Baja |
| Cierre del host | Al detener, el host termina su proceso (`job/ExitAll.java:52`) | Ejecutar el cliente en un proceso aparte | Baja |
| Permisos y accesos | El cliente agrega vibración, bloqueo de suspensión, teclado y guía de TV, además de otro ícono de inicio | Quitar los que no se usen y dejar un solo ícono | Baja |
| JmDNS | 3.6.3 y 3.6.5 | Usar 3.6.5 y volver a probar que la tablet encuentre al celular | Baja |

## Licencias

Los dos proyectos usan GPL-3.0, así que se pueden combinar si el resultado también es GPL-3.0, conserva los avisos y publica el código. El autor de Moonlight pide además cambiar el `applicationId` (`app/build.gradle`, bloque `release`). El nombre y el ícono de la app no deben hacerla pasar por la oficial.

## Tamaño

| APK publicada | Tamaño |
|---|---|
| Mirror 0.0.36 (tres arquitecturas) | 54.9 MB |
| Moonlight 12.2 | 11.1 MB |
| Unificada, estimada | hasta 66 MB |

Si se deja solo arm64, bajaría. No lo he medido.

## Esfuerzo

- Habría que integrar unas 26,900 líneas de Java del cliente, además de su código en C.
- De mi parte calculo unas 2 horas: casi todo sería esperar entre 6 y 10 compilaciones de unos 10 minutos en GitHub.
- De tu parte: repetir la matriz de pruebas en los tres equipos, porque cambiarían el host y el cliente.
- Después, cada actualización de Mirror o de Moonlight tendría que integrarse a mano.

## Opciones

| Opción | Qué obtienes | Riesgo |
|---|---|---|
| **A. Dos apps (recomendada por ahora)** | Espejo en el celular y Moonlight oficial en la tablet, con sus actualizaciones | Ninguno nuevo |
| B. Botón "Usar como tablet" en Espejo | Abre Moonlight si está instalado, o su página de descarga | Muy bajo |
| C. APK unificada con dos módulos y dos procesos | Una sola instalación en todos los equipos | Medio |
| D. Escribir un cliente propio | Control total | Alto: no lo recomiendo |

Si después eliges C, el primer paso sería una prueba mínima: cargar las dos bibliotecas y conectar. Solo si funciona en tus equipos tendría sentido seguir con la interfaz.
