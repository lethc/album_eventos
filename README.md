# Álbum de bodas

Los invitados de una boda comparten sus fotos y felicitaciones desde el teléfono, y aparecen al momento en una pantalla grande durante la fiesta. Son dos partes: una app de Android en Java y un mural web, unidos por Firebase.

![El mural con las fotos y felicitaciones de los invitados](docs/capturas/mural.png)

| Bienvenida | Registro | Publicar | Enviado |
|---|---|---|---|
| ![Pantalla de bienvenida](docs/capturas/bienvenida.png) | ![Crear una cuenta](docs/capturas/registro.png) | ![Elegir la foto y escribir el mensaje](docs/capturas/publicar.png) | ![Confirmación del envío](docs/capturas/enviado.png) |

Las imágenes usan ilustraciones de muestra, no fotos de personas.

## Cómo funciona

1. El invitado instala la app y escanea el QR de la invitación, que abre la boda correcta.
2. Crea su cuenta y acepta los términos de uso de sus fotos.
3. Elige una foto o la toma con la cámara, escribe unas palabras y la envía. Puede compartir hasta diez.
4. El mural la muestra arriba a la izquierda. Cuando la pantalla está llena y pasan 25 segundos sin fotos nuevas, va rotando todas.

La app comprime cada foto y le quita la ubicación y los demás datos EXIF antes de enviarla. Las fotos se guardan en Realtime Database, así que basta el plan gratuito de Firebase.

<img src="docs/capturas/invitacion.png" alt="Invitación con el código QR, lista para imprimir" width="420">

## Probar el mural

Con [Node.js](https://nodejs.org) 24.12 o posterior:

```bash
npm ci
npm start
```

- <http://localhost:3000/?demo=1>: mural de muestra, sin cuenta ni Firebase.
- <http://localhost:3000>: mural real. Pide una cuenta autorizada por los anfitriones.
- <http://localhost:3000/join>: invitación con el QR, para imprimir.

Para verlo desde otro equipo de la misma red, usa `npm start -- --lan` y abre `http://IP_DE_ESTE_EQUIPO:3000`.

## Compilar la app

Abre la carpeta en Android Studio y ejecuta **app**, o desde la terminal:

```bash
./gradlew assembleDebug
```

En Windows es `gradlew.bat assembleDebug`. El APK queda en `app/build/outputs/apk/debug/`. Funciona desde Android 7.

## Usar tu propio Firebase

El repositorio apunta al proyecto de Firebase del autor. Para tu evento crea el tuyo:

1. En la [consola de Firebase](https://console.firebase.google.com) registra una app Android (`com.eduardo.album_eventos`) y una web, activa el acceso con correo y contraseña, y crea una Realtime Database cerrada.
2. Copia `firebase.config.example.json` como `firebase.config.local.json` y complétalo con los datos de las dos apps y del evento.
3. Aplica la configuración y publica las reglas:

```bash
npm run configure -- firebase.config.local.json
npx firebase login
npx firebase deploy --only database --project TU_PROJECT_ID
```

El primer comando solo escribe archivos locales. Después importa `firebase/realtime-seed.json` en la base vacía.

La [guía para anfitriones](docs/guia-anfitriones.md) explica cómo autorizar la pantalla del mural, retirar una foto y cambiar los datos del evento.

## Privacidad

- Cada invitado solo puede leer y escribir su propio álbum. El mural completo lo ven las cuentas que autorizan los anfitriones.
- No se puede publicar sin haber aceptado los términos, y cada foto lleva el nombre con el que se registró la cuenta.
- Lo exigen las [reglas de la base de datos](firebase/database.rules.json), no solo la app.
- Los identificadores de Firebase del repositorio son públicos por diseño. No subas contraseñas ni claves de servicio.

## Pruebas

```bash
./gradlew testDebugUnitTest lintDebug   # pantallas de la app, sin teléfono
npm test                                # rotación y lectura del álbum
npm run test:database                   # reglas, con el emulador de Firebase (necesita Java 21)
```

Ninguna toca un proyecto real.

## Tecnologías

| Parte | Con qué |
|---|---|
| App | Java 17, layouts XML, Android 7 a 16, Firebase BoM 35.3 |
| Mural | HTML, CSS y JavaScript sin framework, Firebase JS 13.5 |
| Servidor local | Node.js y `qrcode` |
| Compilación | Android Gradle Plugin 9.5, Gradle 9.6 |
