package com.eduardo.album_eventos;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Base64;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import java.io.ByteArrayOutputStream;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Cuenta, foto y mensaje sintéticos; limpieza limitada al UID creado por esta prueba. */
final class FirebaseConnectionTest {
    static void run(Context context) throws Exception {
        EventConfig config = new EventConfig(context);
        FirebaseRepository repository = new FirebaseRepository(config);
        String email = "android-test-" + UUID.randomUUID() + "@example.com";
        String password = UUID.randomUUID().toString() + "Aa1!";
        String uid = null;
        try {
            repository.authenticate(email, password, true, "Prueba Android");
            uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
            if (!"Prueba Android".equals(repository.profileName())) throw new AssertionError("No se guardó el nombre del registro");
            if (!config.termsVersion.equals(FirebaseRepository.string(repository.event(config.defaultEvent), "termsVersion")))
                throw new AssertionError("Versión del evento incorrecta");
            repository.acceptTerms(config.defaultEvent, config.termsVersion);
            if (!repository.hasConsent(config.defaultEvent, config.termsVersion)) throw new AssertionError("No se guardó el consentimiento");
            Bitmap bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(0xffead1ca);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, output); bitmap.recycle();
            repository.upload(config.defaultEvent, "¡Feliz boda!", Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP));
            DatabaseReference root = FirebaseDatabase.getInstance().getReference();
            String message = Tasks.await(root.child("Albumes").child(config.defaultEvent).child(uid).child("publicaciones/1/message").get(), 30, TimeUnit.SECONDS).getValue(String.class);
            if (!"¡Feliz boda!".equals(message)) throw new AssertionError("No se guardó la publicación");
            String author = Tasks.await(root.child("Albumes").child(config.defaultEvent).child(uid).child("publicaciones/1/author").get(), 30, TimeUnit.SECONDS).getValue(String.class);
            if (!"Prueba Android".equals(author)) throw new AssertionError("La publicación no usa el nombre del perfil");
            if (Tasks.await(root.child("Usuarios").child(uid).child("uid").get(), 30, TimeUnit.SECONDS).exists())
                throw new AssertionError("El perfil duplica el UID de su ruta");
            repository.signOut(); repository.authenticate(email, password, false, "");
            FirebaseRepository restored = new FirebaseRepository(config); restored.restore();
            if (!restored.hasSession() || !restored.hasConsent(config.defaultEvent, config.termsVersion) || !"Prueba Android".equals(restored.profileName()))
                throw new AssertionError("No se recuperó la sesión y su nombre");
        } finally {
            FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
            if (uid == null && current != null && email.equals(current.getEmail())) uid = current.getUid();
            if (uid != null && current != null && uid.equals(current.getUid())) {
                DatabaseReference root = FirebaseDatabase.getInstance().getReference();
                Tasks.await(root.child("Albumes").child(config.defaultEvent).child(uid).removeValue(), 30, TimeUnit.SECONDS);
                Tasks.await(root.child("Usuarios").child(uid).removeValue(), 30, TimeUnit.SECONDS);
                Tasks.await(current.delete(), 30, TimeUnit.SECONDS);
            }
            repository.signOut();
        }
    }
}
