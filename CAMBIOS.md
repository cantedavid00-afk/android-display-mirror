# Cambios de Espejo

Espejo es una versión modificada de [Mirror](https://github.com/jqssun/android-display-mirror) de jqssun, basada en la versión 0.0.36 (commit `9341986`). Conserva la licencia GPL-3.0 y los créditos originales. Código: <https://github.com/cantedavid00-afk/android-display-mirror>, rama `app-unica`. Desde la versión es2 incluye [Moonlight para Android](https://github.com/moonlight-stream/moonlight-android), también GPL-3.0.

## 0.0.36-es2 (en pruebas)

**Una sola app para los dos equipos**
- Botón "Ver otro celular": Moonlight 12.2 (commit `ac38957`) incluido como submódulo, sin cambios en su código.
- Funciona en su propio proceso, separado del servidor. Las dos bibliotecas nativas comparten nombres internos y no deben cargarse juntas.
- El perfil elegido en la tablet ajusta resolución, FPS, bitrate y ritmo de cuadros.
- El perfil Juegos permite elegir 720p o 1080p, 60 o 30 FPS y 10 o 20 Mbps, siempre con la menor latencia.
- Al transmitir con el perfil Juegos, el celular mantiene despierto el Wi-Fi. Gasta más batería. Desde Android 14 solo funciona con Espejo en pantalla.
- Textos de Moonlight adaptados al español de México y a usar un celular como origen.
- No tiene ícono aparte ni se declara como juego ante Android, para no cambiar cómo trata el celular a la transmisión.

**Correcciones**
- Si otra app ocupa los puertos del servidor, Espejo espera 5 segundos y avisa. La original se queda en "esperando" sin que nadie pueda conectarse (visto en un S10e).
- Si el celular cambia de red o de banda, o enciende el hotspot mientras transmite, vuelve a anunciar su dirección. La original sigue anunciando la anterior y la tablet no lo encuentra (visto en un S22+).
- Desde Android 14, la captura ya no caduca si la tablet tarda más de 5 minutos en conectarse. La original se cierra en ese caso (visto en un S22+).
- Si Android corta la captura antes de que alguien se conecte, la app avisa en lugar de cerrarse.
- Al conectarse la tablet, Espejo ya no se abre encima del juego o la película del celular.
- En horizontal, la barra de navegación ya no tapa la pantalla principal.
- Las últimas opciones de Inicio y Avanzado ya no quedan tapadas por la barra de abajo.
- Si la tablet pide 30 FPS, el celular envía 30. Antes enviaba 60, porque el codificador heredado no baja de ahí (visto en un S22+).
- Al transmitir, el celular muestra la calidad real (por ejemplo, 1920x1080 a 60 FPS) y recuerda que se elige en el equipo donde ves. La tablet la muestra al tocar "Ver otro celular".

**Dependencias**
- JmDNS pasa de 3.6.3 a 3.6.5, la que usa Moonlight.

## 0.0.36-es1 (31 de diciembre de 2026)

**Interfaz**
- Todos los textos están en español de México. El inglés se conserva.
- Pantalla principal con estado, dirección IP, botón Iniciar o Detener y perfiles Películas, Juegos y Ahorro.
- Cada perfil muestra qué elegir en Moonlight.
- Los ajustes técnicos están en Avanzado, con explicación, aviso de Shizuku y Restablecer valores.
- AirPlay y DisplayLink ya no aparecen en la interfaz. Su código sigue en la app.

**Comportamiento**
- Los perfiles activan "Solo duplicar". En la original, con Shizuku autorizado, la tablet podía recibir una pantalla vacía.
- La app muestra y anuncia la IP del hotspot aunque no empiece con 192.168. Ignora datos móviles y VPN.
- Avisa cuando Android corta la captura, por ejemplo al bloquear la pantalla.
- Avisa cuando falta el permiso de micrófono.
- Si el PIN está incompleto, el diálogo se queda abierto y muestra el error.

**Instalación**
- Nombre, color de ícono y `applicationId` propios (`io.github.cantedavid00afk.espejo`) para convivir con la app original.

**Sin cambios**
- El protocolo, el código nativo de Sunshine y los submódulos.
