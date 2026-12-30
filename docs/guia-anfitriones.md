# Guía para anfitriones

Todo se hace en la [consola de Firebase](https://console.firebase.google.com), en **Realtime Database > Datos**. En los ejemplos el evento es `boda-demo`.

## Cómo se guardan los datos

```text
Usuarios/{uid}                            nombre, correo, createdAt
Eventos/boda-demo                         nombres, fecha, contacto, términos, active
Albumes/boda-demo/{uid}                   consentimiento y número de fotos
Albumes/boda-demo/{uid}/publicaciones/1   foto, firma, mensaje y fecha
Proyectores/boda-demo/{uid}/enabled       permiso para la pantalla grande
```

Las contraseñas las gestiona Firebase Authentication y nunca se guardan aquí.

## Autorizar la pantalla del mural

1. Registra desde la app una cuenta solo para la proyección.
2. Copia su UID en **Authentication > Usuarios**.
3. Crea `Proyectores/boda-demo/UID/enabled` con el valor `true`, de tipo booleano.
4. Entra en el mural con esa cuenta.

Esa cuenta puede leer todas las fotos de la boda. Si falta el permiso, el mural muestra el UID y la ruta exacta que hay que crear.

## Cambiar los datos del evento

Edita `Eventos/boda-demo`: nombres, fecha, contacto y plazo de conservación. El texto del consentimiento está en `app/src/main/res/values/strings.xml`; si lo cambias, actualiza también su versión.

Los segundos de espera y de rotación del mural están en `web/firebase-config.js`.

## Retirar fotos

- **Una foto:** elimina `Albumes/boda-demo/UID/publicaciones/NÚMERO`. No bajes el contador de fotos.
- **Todas las de un invitado:** elimina `Albumes/boda-demo/UID`. Podrá volver a aceptar los términos.
- **Una cuenta completa:** elimina primero su álbum y `Usuarios/UID`, y después la cuenta en Authentication. Borrar solo la cuenta no borra sus datos.

Las fotos publicadas antes de pasar a Realtime Database tienen otra copia en Firestore, que también hay que eliminar.

## Límites del plan gratuito

El plan Spark incluye 1 GB guardado, 10 GB de descarga al mes y 100 conexiones a la vez ([tarifas](https://firebase.google.com/pricing/)). Cada vez que se recarga el mural se descarga el álbum entero. Revisa **Uso** en la consola antes del evento.
