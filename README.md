# ol producciones aplicación para escuchar radio en Android

Versión oficial 4.1. Creado por Osvaldo Luis Ortiz Martínez.

Aplicación para Android para escuchar y sintonizar emisoras de radio por internet. Pensada para que la puedan usar personas ciegas con lector de pantalla (TalkBack) y que también se vea clara.

## Qué hace
- Lista de emisoras incluidas, en orden alfabético por nombre.
- Agregar tu propia emisora: escribes el nombre y pegas el enlace, y queda guardada.
- Pausar, seguir y detener la radio.
- Botón "Sonido" con modos: Normal, Voz clara, Más graves, Más agudos y brillo, Más volumen (usa los efectos de audio que trae Android; depende de cada teléfono).
- Fondos de colores y bienvenida hablada.
- Sección "Contáctanos" para enviar enlaces de radios por WhatsApp.

## Descargar
En la sección **Releases** de este repositorio está el archivo `.apk` listo para instalar (Android 5.0 o más nuevo). Se instala encima de las versiones anteriores de la app (mismo paquete `com.olproducciones.musica` y misma firma).

## Compilar
Necesitas JDK 17 y el Android SDK (build-tools 34.0.0, android-34). Con tu propia llave:

    KS_FILE=/ruta/llave.jks KS_PASS=tu_contraseña bash build.sh

La llave de firma oficial no está en este repositorio. Una APK firmada con otra llave no se instala encima de la oficial.

## Notas honestas
- Las emisoras son de terceros. Los enlaces pueden cambiar o dejar de funcionar.
- No se verificó en teléfono real ni con TalkBack antes de publicar esta versión.
- La app no descarga música ni de YouTube ni de Spotify.
