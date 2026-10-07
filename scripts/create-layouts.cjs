// Genera los layouts XML nativos. Ejecutar: node scripts/create-layouts.cjs
const fs = require('node:fs');
const path = require('node:path');
const directory = path.join(__dirname, '../app/src/main/res/layout');
const text = (id, value, style = 'Body', extra = '') => `<TextView ${id ? `android:id="@+id/${id}"` : ''} style="@style/${style}" android:layout_width="match_parent" android:layout_height="wrap_content" android:text="${value}" ${extra}/>`;
const space = n => `<Space android:layout_width="1dp" android:layout_height="${n}dp"/>`;
const button = (id, label, secondary = false) => `<Button android:id="@+id/${id}" style="@style/${secondary ? 'SecondaryButton' : 'PrimaryButton'}" android:layout_width="match_parent" android:layout_height="56dp" android:text="${label}"/>`;
const textAction = (id, label) => `<Button android:id="@+id/${id}" style="@style/TextActionButton" android:layout_width="wrap_content" android:layout_height="48dp" android:layout_gravity="center_horizontal" android:text="${label}"/>`;
const field = (id, hint, type, extra = '') => `<EditText android:id="@+id/${id}" style="@style/Field" android:layout_width="match_parent" android:layout_height="wrap_content" android:hint="${hint}" android:inputType="${type}" ${extra}/>`;
const badge = text('demo_badge', 'DEMOSTRACIÓN · SIN ENVÍOS REALES', 'Eyebrow', 'android:padding="12dp" android:visibility="gone"');
const common = `<ProgressBar android:id="@+id/progress" android:layout_width="32dp" android:layout_height="32dp" android:layout_gravity="center_horizontal" android:layout_marginTop="12dp" android:visibility="gone"/>` + text('status', '', 'Body', 'android:visibility="gone" android:layout_marginTop="12dp" android:padding="12dp" android:background="@drawable/input_background"');
const brand = text('', 'EL ÁLBUM DE NUESTRA BODA', 'Eyebrow') + space(16);
function write(name, body) {
  const xml = `<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android" android:id="@+id/content" android:layout_width="match_parent" android:layout_height="match_parent" android:background="@color/ivory">
<ScrollView android:layout_width="match_parent" android:layout_height="match_parent" android:fillViewport="true" android:clipToPadding="false">
<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="28dp" android:gravity="center_vertical">
${brand}${badge}${body}${common}
</LinearLayout></ScrollView></FrameLayout>`;
  fs.writeFileSync(path.join(directory, name + '.xml'), xml);
}
write('screen_welcome',
  `<FrameLayout android:layout_width="220dp" android:layout_height="230dp" android:layout_gravity="center_horizontal" android:background="@drawable/hero_background">
  <ImageView android:layout_width="160dp" android:layout_height="160dp" android:layout_gravity="center" android:src="@drawable/ic_wedding" android:contentDescription="@null"/>
  </FrameLayout>` + space(28) + text('couple', 'Nuestra boda', 'Title') + space(10) +
  text('event_date', 'Un día para recordar', 'Body', 'android:gravity="center"') + space(22) +
  text('', 'Cada mirada, cada abrazo,\ncada recuerdo cuenta.', 'Title', 'android:textSize="25sp"') + space(12) +
  text('', 'Comparte tus fotos y unas palabras para los novios. Juntos crearemos un álbum inolvidable.', 'Body', 'android:gravity="center"') +
  space(28) + button('primary', 'Quiero ser parte') + space(18) +
  text('', 'HECHO CON AMOR, PARA RECORDAR SIEMPRE', 'Eyebrow'));
write('screen_auth',
  text('auth_title', 'Qué alegría verte', 'Title') + space(12) + text('', 'Entra con tu correo o crea una cuenta para compartir tus recuerdos.', 'Body', 'android:gravity="center"') +
  space(28) + field('register_name', 'Tu nombre', 'textPersonName|textCapWords', 'android:autofillHints="personName" android:maxLength="60" android:maxLines="1" android:visibility="gone"') +
  `<Space android:id="@+id/register_name_spacing" android:layout_width="1dp" android:layout_height="12dp" android:visibility="gone"/>` +
  field('email', 'Correo electrónico', 'textEmailAddress', 'android:autofillHints="emailAddress" android:maxLines="1"') + space(12) +
  field('password', 'Contraseña · mínimo 6 caracteres', 'textPassword', 'android:saveEnabled="false" android:autofillHints="password" android:maxLines="1"') + space(12) +
  field('confirm_password', 'Repite tu contraseña', 'textPassword', 'android:saveEnabled="false" android:visibility="gone" android:maxLines="1"') + space(22) +
  button('primary', 'Entrar al álbum') + space(10) + button('secondary', 'Soy nuevo · Crear cuenta', true) + space(12) +
  textAction('forgot', 'Olvidé mi contraseña') + space(4) + textAction('back', 'Volver a la bienvenida'));
write('screen_profile',
  text('', '¿Cómo te llamas?', 'Title') + space(12) +
  text('', 'Tu cuenta aún no tiene nombre. Escríbelo una sola vez y acompañará automáticamente tus fotos y felicitaciones.', 'Body', 'android:gravity="center"') + space(28) +
  field('profile_name', 'Tu nombre', 'textPersonName|textCapWords', 'android:autofillHints="personName" android:maxLength="60" android:maxLines="1"') + space(20) +
  button('primary', 'Guardar mi nombre') + space(10) + textAction('secondary', 'Cerrar sesión'));
write('screen_terms',
  text('', 'Un recuerdo compartido', 'Title') + space(12) + text('', 'Antes de continuar, queremos que sepas cómo cuidaremos tus fotografías.', 'Body', 'android:gravity="center"') + space(24) +
  text('', '@string/terms_text', 'Body', 'android:padding="20dp" android:background="@drawable/input_background"') + space(12) +
  text('event_policy', 'Contacto y conservación', 'Body', 'android:padding="20dp" android:background="@drawable/input_background"') + space(12) +
  text('terms_version', 'Consentimiento', 'Eyebrow') + space(16) +
  `<CheckBox android:id="@+id/accept" android:layout_width="match_parent" android:layout_height="wrap_content" android:minHeight="60dp" android:text="He leído y acepto los términos y el uso de mis fotos en el álbum y la proyección de esta boda." android:textColor="@color/ink" android:textSize="15sp" android:buttonTint="@color/rose_dark"/>` +
  space(18) + button('primary', 'Aceptar y continuar') + space(10) + button('secondary', 'Salir del álbum', true));
write('screen_upload',
  text('', 'Un instante para siempre', 'Title') + space(12) + text('couple', 'Nuestra boda', 'Eyebrow') + space(22) +
  `<FrameLayout android:layout_width="match_parent" android:layout_height="220dp" android:background="@drawable/input_background" android:clipToOutline="true">
  <ImageView android:id="@+id/photo" android:layout_width="match_parent" android:layout_height="match_parent" android:scaleType="centerCrop" android:contentDescription="Vista previa de la fotografía"/>
  <LinearLayout android:id="@+id/photo_placeholder" android:layout_width="match_parent" android:layout_height="match_parent" android:orientation="vertical" android:gravity="center" android:padding="24dp">
  <ImageView android:layout_width="70dp" android:layout_height="70dp" android:src="@drawable/ic_wedding" android:contentDescription="@null"/>
  ${text('', 'Tu recuerdo empieza aquí', 'Title', 'android:textSize="21sp"')}${space(8)}${text('', 'Una foto que cuente una historia', 'Body', 'android:gravity="center"')}
  </LinearLayout></FrameLayout>` + space(12) +
  `<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal">
  <Button android:id="@+id/gallery" style="@style/PhotoChoiceButton" android:layout_width="0dp" android:layout_weight="1" android:layout_height="56dp" android:drawableStart="@drawable/ic_gallery" android:text="Elegir foto"/>
  <Space android:layout_width="10dp" android:layout_height="1dp"/>
  <Button android:id="@+id/camera" style="@style/PhotoChoiceButton" android:layout_width="0dp" android:layout_weight="1" android:layout_height="56dp" android:drawableStart="@drawable/ic_camera" android:text="Usar cámara"/>
  </LinearLayout>` + space(24) + text('', 'TU FELICITACIÓN', 'Eyebrow', 'android:gravity="start"') + space(10) +
  text('author', 'Tu nombre aparecerá junto a tu foto.', 'Body', 'android:textSize="14sp"') + space(12) +
  field('message', 'Unas palabras para los novios…', 'textMultiLine|textCapSentences', 'android:maxLength="280" android:minLines="3" android:gravity="top"') + space(12) +
  text('', 'Tu foto y felicitación aparecerán en la pantalla de la boda. Puedes compartir hasta 10 recuerdos.', 'Body', 'android:textSize="13sp"') + space(20) +
  button('primary', 'Compartir este recuerdo') + space(12) + button('privacy', 'Cómo se utilizan mis fotos', true) + space(10) + button('secondary', 'Cerrar sesión', true));
write('screen_success',
  `<ImageView android:layout_width="140dp" android:layout_height="140dp" android:layout_gravity="center_horizontal" android:src="@drawable/ic_wedding" android:contentDescription="@null"/>` + space(28) +
  text('', 'Gracias por tanto cariño', 'Title') + space(16) + text('success_description', 'Tu foto y tus palabras ya forman parte del álbum. Pronto las verás en la pantalla de la boda.', 'Body', 'android:gravity="center"') + space(20) +
  text('couple', 'Nuestra boda', 'Eyebrow') + space(32) + button('primary', 'Compartir otro recuerdo') + space(12) + button('secondary', 'Volver a la bienvenida', true));
