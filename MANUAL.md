# Manual de Espejo

Espejo envía la pantalla y el audio de tu celular a una tablet. Es **la misma app en los dos equipos** y no necesita internet: basta con que estén en la misma red.

## Instalar

1. Copia el mismo APK al celular y a la tablet, ábrelo y permite la instalación.
2. En el **celular**, acepta el permiso de **micrófono** al abrir Espejo. Android lo exige para capturar el audio de otras apps. En la tablet puedes rechazarlo.

## Conectar

1. Activa el **hotspot** del celular, de preferencia en la banda de 5 GHz, y conecta la tablet. También sirve una red Wi-Fi de 5 GHz.
2. En el **celular**, elige un perfil y toca **Transmitir este celular**. Acepta compartir **toda la pantalla**.
3. En la **tablet**, elige el mismo perfil, toca **Ver otro celular** y elige tu celular. Si no aparece, toca **+** y escribe la **dirección IP** que muestra el celular.
4. La primera vez, la tablet muestra un PIN de 4 dígitos. Escríbelo en el celular, con Espejo abierto en la pantalla.
5. En la tablet, toca **Desktop**. Abre la película o el juego en el celular.

Para terminar, toca **Detener** en el celular. La app se cierra y se vuelve a abrir sola: es normal.

La app oficial de Moonlight también funciona como cliente. En ese caso, elige a mano los valores de la tabla de perfiles.

## Perfiles

La resolución, los FPS y el bitrate los decide el equipo donde **ves** la imagen, no el que transmite. Por eso conviene elegir el perfil en los dos. Mientras transmites, el celular muestra la calidad real, por ejemplo "1920x1080 a 60 FPS".

| Perfil | En el celular que transmite | En la tablet |
|---|---|---|
| Películas | Quita los bordes negros | 1080p, 60 FPS, 20 Mbps, ritmo de cuadros Equilibrado |
| Juegos | Mantiene despierto el Wi-Fi; gasta más batería | 720p o 1080p, 60 o 30 FPS, 10 o 20 Mbps, siempre con la menor latencia posible |
| Ahorro | Sin ajustes adicionales | 720p, 60 FPS, 5 Mbps, Equilibrado |

Se aplican al tocar **Ver otro celular** después de cambiar de perfil. Si luego cambias algo en los ajustes de esa pantalla (el engrane), se conserva hasta que elijas otro perfil.

En la tablet, al elegir **Juegos** aparecen las opciones de resolución, tasa de cuadros y bitrate. De inicio vienen 720p, 60 FPS y 10 Mbps. Para verse mejor, elige 1080p con 20 Mbps en una red de 5 GHz.

Pon el celular en **horizontal**. En vertical, la imagen ocupa solo una franja de la tablet y se ve con menos detalle.

Son puntos de partida: si la imagen se traba, baja el bitrate.

## Control Bluetooth

Conéctalo al **celular**, no a la tablet. Los juegos lo usan como siempre. Para controlar el celular desde la tablet sí se necesita Shizuku.

## Problemas comunes

| Qué pasa | Qué hacer |
|---|---|
| La tablet no encuentra el celular | Revisa que estén en la misma red y agrega la IP a mano |
| Conecta, pero no hay video ni audio | Revisa el aviso de permiso de micrófono en Espejo |
| 1080p se ve como 720p | Elige el perfil y la resolución en la **tablet** y vuelve a entrar. El celular debe decir "1920x1080" |
| La imagen se congeló al bloquear el celular | Toca Detener y vuelve a transmitir. Mantén la pantalla encendida |
| Una app se ve en negro | Su contenido está protegido y no se puede transmitir |
| La imagen se acerca de más | Usa Juegos o apaga "Llenar la imagen para quitar los bordes negros" en Avanzado |
| Se ve mal o falla el video | En Avanzado, Ajustes de Sunshine, apaga H.265 |
| Dice "No se pudo iniciar" | Otra app ocupa una conexión. Toca Detener y vuelve a transmitir. Si tienes Mirror abierta, ciérrala: usan los mismos puertos |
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
