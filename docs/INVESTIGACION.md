# Investigación (Fase 0)

Consultado el 31 de diciembre de 2026. Todas las páginas de la lista abrieron. Solo se anota lo que afecta a este proyecto.

## Repositorio original

Fuente: https://github.com/jqssun/android-display-mirror, commit `9341986` (30 de octubre de 2026), que sigue siendo el más reciente de `main` y corresponde a la versión 0.0.36.

| Dato del prompt | Verificado en | Resultado |
|---|---|---|
| applicationId, minSdk 26, targetSdk y compileSdk 37 | `app/build.gradle:14-20` | Correcto |
| NDK 27.0.12077973 y CMake 4.1.2 | `app/build.gradle:15,77` | Correcto |
| JDK 21 y Go 1.25.10 | `.github/workflows/apk.yml:30,36` | Correcto |
| Submódulos | `.gitmodules` | Correcto: son 7, más 2 anidados en moonlight-common-c (enet y simde). Los 9 commits fijados existen |
| build.sh va antes de Gradle | `build.sh`, `apk.yml:44-45` | Correcto |
| El workflow firma con secretos | `apk.yml:41-42` | Correcto |

Datos que no estaban en el prompt:

- Gradle 9.8.1 (`gradle-wrapper.properties:3`) y Android Gradle Plugin 9.4.1 (`gradle/libs.versions.toml`).
- El proyecto **no tiene ninguna prueba**: en `app/src` solo existe `main`.
- La compilación descarga código de internet: Boost 1.86 desde GitHub (`Boost_Sunshine.cmake`) y OpenSSL 3.5.5 desde `mirror.viaduck.org` (`BuildOpenSSL.cmake:182`). Si ese servidor falla, no compila.
- OpenSSL necesita además `python3`, `patch`, `perl` y `make`.
- `build.sh:15` borra y vuelve a crear `/tmp/airplaylib`.
- El autor compiló este mismo commit en GitHub Actions con éxito en unos 15 minutos.
- El APK oficial pesa 54.9 MB.

Licencia: GPL-3.0. Si distribuyo el APK, debo ofrecer el código correspondiente y conservar avisos y créditos.

## Captura de pantalla (MediaProjection)

Fuente: https://developer.android.com/media/grow/media-projection

- Hay que pedir permiso en cada sesión. En Android 14 o superior, reutilizar el permiso o llamar dos veces a `createVirtualDisplay()` lanza `SecurityException`.
- Desde Android 15 QPR1, **la proyección se detiene al bloquear la pantalla**. También aparece un indicador en la barra de estado con el que se puede detener.
- Cuando se detiene, el sistema llama a `onStop()`. La app debe liberar recursos y actualizar su interfaz.
- Desde Android 14, el usuario puede compartir una sola app. Mirror pide la pantalla completa (`MainActivity.java:350-352`).

## Captura de audio

Fuente: https://developer.android.com/media/platform/av-capture

- Requiere Android 10, el permiso `RECORD_AUDIO` y la autorización de captura.
- Solo se captura audio de uso multimedia, juego o desconocido, y solo si la app de origen lo permite.
- Las apps hechas para Android 9 o anterior no lo permiten por defecto. Las de Android 10 en adelante sí, salvo que lo desactiven.
- Consecuencia: **habrá apps que se vean pero no se oigan**, y no es un error de Mirror.

## Codificador (MediaCodec)

Fuente: https://developer.android.com/reference/android/media/MediaCodec

- Mirror usa una superficie de entrada, que es la vía recomendada para video y evita copias en la entrada.
- `PARAMETER_KEY_LOW_LATENCY` está documentado para **decodificar**. No sirve para acelerar el host.

## Idiomas

Fuente: https://developer.android.com/guide/topics/resources/localization

- Si falta un texto en `values/strings.xml`, la app se cierra en los idiomas sin traducción. Todo texto nuevo debe ir en `values/` **y** en `values-es/`.
- `values-es` se usa cuando el sistema está en español. Con el celular en inglés, la app saldría en inglés.
- Hay 170 textos y 14 están marcados como no traducibles: quedan **156 por traducir**.

## Shizuku

Fuente: https://shizuku.rikka.app/guide/setup/

- En Android 11 o superior se activa sin computadora, con depuración inalámbrica. En Android 10 hace falta una computadora con adb.
- **Hay que activarlo de nuevo después de cada reinicio.**
- Xiaomi, OPPO, OnePlus, Huawei, Meizu y Sony requieren pasos adicionales.

## Sunshine y Moonlight

Fuentes: https://github.com/LizardByte/Sunshine, https://github.com/moonlight-stream/moonlight-android y https://github.com/moonlight-stream/moonlight-common-c

- Sunshine recomienda 5 GHz y 802.11ac en ambos equipos.
- El Sunshine oficial es para computadoras. La versión de Mirror es una adaptación propia, basada en `v2025.122.141614` (`SunshineServer.java:15`), así que no recibe sus mejoras automáticamente.
- moonlight-common-c exige su propia versión de ENet y es incompatible con otras. Es el conflicto principal que habría que estudiar en la Fase 6.

## Direcciones IP del hotspot

Fuentes en AOSP: [Android 11](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android11-release/packages/Tethering/src/com/android/networkstack/tethering/PrivateAddressCoordinator.java), línea 70, y [Android 13](https://android.googlesource.com/platform/packages/modules/Connectivity/+/refs/heads/android13-release/Tethering/src/com/android/networkstack/tethering/PrivateAddressCoordinator.java), líneas 93-94.

- Android 11 usa `192.168.x.x` con números al azar, así que la IP puede cambiar entre sesiones.
- Android 13 considera además `172.16.0.0/12` y `10.0.0.0/8`.
- Los fabricantes pueden cambiar esto. PENDIENTE DE PRUEBA en mis equipos.
