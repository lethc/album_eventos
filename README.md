# Álbum de bodas

Android en Java y layouts XML, con Firebase Authentication (correo/contraseña), Realtime Database y mural web. La conexión sigue el esquema de Gestion502: plugin Google Services, app/google-services.json, FirebaseAuth.getInstance() y FirebaseDatabase.getInstance().getReference().

## Acceder a la base de datos

Proyecto activo: **album-de-bodas**, plan **Spark**. Abre [Realtime Database > Datos](https://console.firebase.google.com/project/album-de-bodas/database/album-de-bodas-default-rtdb/data). La URL del SDK es https://album-de-bodas-default-rtdb.firebaseio.com.

```text
Usuarios/{uid}                         nombre, correo, createdAt
Eventos/boda-demo                      nombres, fecha, contacto, términos, active
Albumes/boda-demo/{uid}                 consentimiento y contador
Albumes/boda-demo/{uid}/publicaciones/1 foto, firma, mensaje y fecha
Proyectores/boda-demo/{uid}/enabled     permiso para la pantalla grande
```

Usuarios y Albumes aparecen cuando se registra un invitado y acepta los términos. El nombre se pide en el registro y se guarda en Usuarios/{uid}/nombre. Una cuenta anterior sin nombre lo completa una sola vez después de entrar. Firebase no conserva nodos vacíos. Las contraseñas se gestionan en Authentication; nunca se guardan en Usuarios. En [Authentication > Usuarios](https://console.firebase.google.com/project/album-de-bodas/authentication/users) puedes consultar los correos y UID.

Los registros nuevos usan el UID únicamente como clave de la ruta, sin repetirlo dentro del perfil, álbum o publicación. Cada publicación conserva author, message, imageBase64 y createdAt; author se obtiene automáticamente del nombre del perfil y las reglas exigen que coincida. Esa copia permite mostrar la firma en el mural sin concederle acceso a los correos. Se admiten los campos uid de los datos anteriores para conservar las fotos y las cuentas existentes.

Para acceder desde Java, por ejemplo:

```java
FirebaseAuth auth = FirebaseAuth.getInstance();
DatabaseReference evento = FirebaseDatabase.getInstance()
    .getReference("Eventos").child("boda-demo");
evento.get().addOnSuccessListener(snapshot -> {
    String nombres = snapshot.child("coupleNames").getValue(String.class);
});
```

El usuario debe haber iniciado sesión para leer el evento. FirebaseRepository.java contiene las operaciones de registro, ingreso, recuperación de contraseña, consentimiento y publicación. La actividad ejecuta esas operaciones fuera del hilo de la interfaz. El SDK conserva la sesión y renueva sus tokens. Al actualizar desde la conexión REST anterior se requiere iniciar sesión una vez; las cuentas de Authentication siguen siendo las mismas.

## Ejecutar Android y el mural

Abre esta carpeta en Android Studio, sincroniza Gradle y ejecuta **app** en el dispositivo USB. APK: app/build/outputs/apk/debug/app-debug.apk. La app está registrada con el paquete com.eduardo.album_eventos y el archivo google-services.json corresponde a Album de Bodas.

```powershell
npm ci
npm start
```

- [Mural real](http://localhost:3000).
- [Mural de muestra](http://localhost:3000/?demo=1).
- [Invitación QR](http://localhost:3000/join).

El mural real necesita una cuenta de proyección. Registra la cuenta desde Android, copia su UID desde Authentication y, como anfitrión en la consola, crea **Proyectores/boda-demo/UID/enabled = true**, de tipo booleano. La ruta del campo es `Proyectores/boda-demo/UID/enabled`. Ingresa en el mural con ese correo y contraseña. Si faltan permisos, el mural muestra el UID y la ruta exacta que debes autorizar. Usa una cuenta destinada a los anfitriones, porque permite leer todas las fotos de la boda.

Para otra computadora de la misma red:

```powershell
npm start -- --lan
```

Abre http://IP_DE_ESTA_PC:3000. El servidor sirve sólo web/. Desde un teléfono, localhost apunta al propio teléfono. El mural real necesita Internet para Firebase y el SDK; la demo usa ilustraciones locales.

## Flujo y fotos

Instala la app y escanea el QR: bodaalbum://event/boda-demo abre la bienvenida. El QR no instala la aplicación. La bienvenida ofrece el botón «Quiero ser parte», que abre el acceso al álbum. El registro pide nombre, correo y contraseña; el inicio de sesión pide correo y contraseña. Después de aceptar los términos, los invitados eligen una foto de la galería o usan la cámara y escriben únicamente su felicitación. El nombre de la cuenta aparece como información y acompaña automáticamente las publicaciones. El envío se confirma después de guardarlo en Firebase.

Cada JPEG se comprime y guarda en Base64 dentro de Realtime Database. No utiliza Cloud Storage ni requiere activar Blaze. Se eliminan EXIF y ubicación; se admiten fotos de entrada de hasta 30 MB, con máximo inicial de 1200 px, JPEG de hasta 180000 bytes y Base64 de hasta 240000 caracteres. Hay hasta diez publicaciones en el álbum de cada invitado, firma de 60 caracteres y mensaje de 280. La transacción guarda foto y contador juntos.

La [tarifa oficial de Realtime Database](https://firebase.google.com/pricing/) indica para Spark 1 GB almacenado, 10 GB de descargas al mes y 100 conexiones simultáneas. Recargar el mural descarga otra vez el álbum. Revisa Uso en la consola; al agotar la cuota pueden fallar operaciones. El proyecto conserva Spark.

La foto más reciente aparece arriba a la izquierda. Tras llenar la cuadrícula y pasar 25 segundos sin nuevos envíos, rota cada 14 segundos con una cola aleatoria que recorre todas las fotos. Los tiempos se ajustan en la configuración. Incluye animación suave, pausa, pantalla completa y QR; respeta movimiento reducido.

## Configuración y reglas

El evento actual usa Nuestra boda y Un día para recordar. Personaliza Eventos/boda-demo en la consola, incluidos contacto y conservación. La conservación y retirada se gestionan manualmente. El texto del consentimiento está en app/src/main/res/values/strings.xml y corresponde a la versión 2026-10-07.

Para otro proyecto, registra Android y web en Firebase, habilita Email/Password y crea Realtime Database inicialmente cerrada. Completa firebase.config.example.json en firebase.config.local.json con los identificadores públicos de ambas apps y la URL exacta de la base de datos:

```powershell
npm run configure -- firebase.config.local.json
npx firebase login
npx firebase deploy --only database --project TU_PROJECT_ID
```

El script prepara google-services.json, la configuración Android/web y firebase/realtime-seed.json. No escribe en Firebase. Importa el seed sólo en una base vacía; en una base con datos añade únicamente Eventos/EVENT_ID para evitar sobrescribir usuarios o fotos. También puedes descargar google-services.json desde Configuración del proyecto > Tus apps > Android.

Las reglas de firebase/database.rules.json permiten a cada invitado leer/escribir su perfil y álbum, exigen nombre en el registro y consentimiento para publicar, y comprueban tamaño, firma y contador. El nombre se completa una sola vez. Sólo Proyectores autorizados leen el mural completo. Los clientes no pueden crear permisos de proyección ni editar metadatos del evento. Las reglas de Gestion502 estaban abiertas; no se trasladó ese acceso público al álbum.

Para retirar una foto, los anfitriones eliminan Albumes/EVENT_ID/UID/publicaciones/NUMERO desde la consola; no disminuyas el contador de un álbum activo. Eliminar el álbum completo retira todas las fotos del invitado y permite volver a aceptar los términos. Borrar una cuenta de Authentication no borra sus datos automáticamente: retira primero su álbum y su perfil Usuarios/UID. Nunca publiques contraseñas o claves privadas de servicio en Android ni web.

## Verificación

AGP 8.10.1, Gradle 8.11.1, Java 17, SDK 35, Android mínimo API 23, Firebase BoM 34.6.0 compatible con estas herramientas. Las fuentes de la aplicación son Java/XML.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat assembleDebug assembleDebugAndroidTest lintDebug
npm test
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
npm run test:database
```

Se verificaron compilación y Lint sin errores, cinco pruebas de rotación, lectura de publicaciones RTDB como arrays/objetos y 28 casos de reglas con el emulador oficial. En el teléfono M2101K6G por USB se comprobaron registro real con nombre, login, sesión, lectura del evento, consentimiento y foto/mensaje con firma automática en Realtime Database. Los datos y la cuenta sintéticos de la prueba se eliminaron. También pasó la prueba de bienvenida, nombre obligatorio en el registro, login sin nombre y publicación sin un campo de nombre editable. La cámara física y la proyección con una cuenta autorizada del anfitrión requieren su prueba durante el montaje del evento.

Diagnóstico USB: powershell -ExecutionPolicy Bypass -File ./scripts/check-device.ps1. Si aparece unauthorized, desbloquea el teléfono y acepta la depuración USB.

## Datos anteriores

Se copió a Albumes/boda-demo la publicación que existía en Firestore, manteniendo su UID, imagen, autor, mensaje, contador y versión de consentimiento. Las fechas se trasladaron con la precisión de segundos mostrada por la consola. El documento original y su consentimiento siguen conservados en Firestore; el mural nuevo lee Realtime Database. La retirada de esa foto debe incluir su copia original en Firestore para cumplir la solicitud de eliminación completa. Las cuentas de Authentication permanecen en el mismo proyecto. Las cuentas anteriores completan Usuarios/UID/nombre una sola vez al entrar en Android; la cuenta admin y su permiso de proyección se conservan.


## Cuenta administradora del mural

Correo: admin@gmail.com. UID: OXZFJMboXJgpeJ7OIUMKeo99eBP2.
Se habilitó Proyectores/boda-demo/OXZFJMboXJgpeJ7OIUMKeo99eBP2/enabled = true (booleano), con autorización del propietario. Permite leer todas las fotos de boda-demo en el mural.
Abre http://localhost:3000 e ingresa con ese correo y la contraseña que definiste directamente en Firebase. La contraseña no se guarda en el código ni en esta guía.
