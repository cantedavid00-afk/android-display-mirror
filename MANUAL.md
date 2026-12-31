# Manual de Espejo

Espejo envía la pantalla y el audio de tu celular a una tablet con Moonlight. No necesita internet: basta con que los dos estén en la misma red.

## Instalar

1. Copia el APK al celular, ábrelo y permite la instalación.
2. En la tablet, instala **Moonlight**.
3. Al abrir Espejo por primera vez, acepta el permiso de **micrófono**. Android lo exige para capturar el audio de otras apps.

## Conectar

1. Activa el **hotspot** del celular, de preferencia en la banda de 5 GHz, y conecta la tablet. También sirve una red Wi-Fi de 5 GHz.
2. En Espejo, elige un perfil y toca **Iniciar**. Acepta compartir **toda la pantalla**.
3. En la tablet, abre Moonlight y elige tu celular. Si no aparece, agrega la **dirección IP** que muestra Espejo.
4. La primera vez, Moonlight muestra un PIN de 4 dígitos. Escríbelo en el celular, con Espejo abierto en la pantalla.
5. Abre la película o el juego en el celular.

Para terminar, toca **Detener**. La app se cierra y se vuelve a abrir sola: es normal.

## Perfiles

El celular no decide la resolución, los FPS ni el bitrate: se eligen en los ajustes de Moonlight.

| Perfil | En el celular | En Moonlight |
|---|---|---|
| Películas | Quita los bordes negros | 1080p, 60 FPS, 20 Mbps, ritmo de cuadros Equilibrado |
| Juegos | Sin ajustes adicionales | 720p, 60 FPS, 10 Mbps, menor latencia posible |
| Ahorro | Igual que Juegos | 720p, 60 FPS, 5 Mbps, Equilibrado |

Son puntos de partida: si la imagen se traba, baja el bitrate.

## Control Bluetooth

Conéctalo al **celular**, no a la tablet. Los juegos lo usan como siempre. Para controlar el celular desde la tablet sí se necesita Shizuku.

## Problemas comunes

| Qué pasa | Qué hacer |
|---|---|
| La tablet no encuentra el celular | Revisa que estén en la misma red y agrega la IP a mano |
| Conecta, pero no hay video ni audio | Revisa el aviso de permiso de micrófono en Espejo |
| La imagen se congeló al bloquear el celular | Toca Detener y luego Iniciar. Mantén la pantalla encendida |
| Una app se ve en negro | Su contenido está protegido y no se puede transmitir |
| La imagen se acerca de más | Usa Juegos o apaga "Llenar la imagen para quitar los bordes negros" en Avanzado |
| Se ve mal o falla el video | En Avanzado, Ajustes de Sunshine, apaga H.265 |
| No inicia y también tienes Mirror | Cierra Mirror: las dos apps usan el mismo puerto |
| Cambiaste algo y ya no funciona | Avanzado, **Restablecer valores**. No borra los dispositivos emparejados |

## Firmar la versión final

La firma demuestra que las actualizaciones son tuyas. La llave se queda en tu computadora.

1. En una terminal de Git Bash, dentro del proyecto, crea la llave. Solo se hace una vez:
   `bash scripts/08_firmar.sh --crear-llave`
2. Guarda una copia de `espejo.jks` y su contraseña en un lugar seguro. No las compartas ni las escribas en un chat.
3. Descarga `app-release-unsigned.apk` de GitHub Actions y fírmalo:
   `bash scripts/08_firmar.sh app-release-unsigned.apk`
4. El APK firmado y su SHA-256 quedan en la carpeta `logs`.

Los APK debug usan otra firma. Desinstala el debug antes de instalar la versión final; tendrás que emparejar la tablet otra vez.
