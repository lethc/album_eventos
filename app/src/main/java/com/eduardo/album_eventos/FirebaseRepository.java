package com.eduardo.album_eventos;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.Transaction;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** SDK oficial, igual que Gestion502. Llamar desde el worker de la actividad. */
final class FirebaseRepository {
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final DatabaseReference usuarios = FirebaseDatabase.getInstance().getReference("Usuarios");
    private final DatabaseReference eventos = FirebaseDatabase.getInstance().getReference("Eventos");
    private final DatabaseReference albumes = FirebaseDatabase.getInstance().getReference("Albumes");
    FirebaseRepository(EventConfig config) {
        if (!config.projectId.equals(com.google.firebase.FirebaseApp.getInstance().getOptions().getProjectId()))
            throw new IllegalStateException("google-services.json corresponde a otro proyecto.");
    }
    boolean hasSession() { return auth.getCurrentUser() != null; }
    private FirebaseUser user() throws Exception {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) throw new Exception("Inicia sesión para continuar.");
        return user;
    }
    void authenticate(String email, String password, boolean register, String name) throws Exception {
        if (register) name = validName(name);
        try {
            if (register) Tasks.await(auth.createUserWithEmailAndPassword(email, password), 40, TimeUnit.SECONDS);
            else Tasks.await(auth.signInWithEmailAndPassword(email, password), 40, TimeUnit.SECONDS);
        } catch (Exception e) { throw readable(e); }
        // Si falla este guardado, la cuenta puede completar su nombre al volver a entrar.
        if (register) saveName(name);
    }
    String profileName() throws Exception {
        String name = Tasks.await(usuarios.child(user().getUid()).child("nombre").get(), 30, TimeUnit.SECONDS).getValue(String.class);
        return name == null ? "" : name.trim();
    }
    void saveName(String name) throws Exception {
        String normalized = validName(name);
        DatabaseReference profile = usuarios.child(user().getUid());
        DataSnapshot existing = Tasks.await(profile.get(), 30, TimeUnit.SECONDS);
        String previous = existing.child("nombre").getValue(String.class);
        if (previous != null && !previous.trim().isEmpty()) {
            if (!previous.equals(normalized)) throw new Exception("Tu cuenta ya tiene un nombre registrado.");
            return;
        }
        if (existing.exists()) {
            // Completa las cuentas anteriores conservando su correo y fecha originales.
            Tasks.await(profile.child("nombre").setValue(normalized), 30, TimeUnit.SECONDS);
        } else {
            Map<String, Object> data = new HashMap<>();
            data.put("nombre", normalized); data.put("correo", user().getEmail()); data.put("createdAt", ServerValue.TIMESTAMP);
            Tasks.await(profile.setValue(data), 30, TimeUnit.SECONDS);
        }
    }
    private static String validName(String name) throws Exception {
        String normalized = name == null ? "" : name.trim();
        if (normalized.isEmpty() || normalized.length() > 60)
            throw new Exception("Escribe tu nombre, de hasta 60 caracteres.");
        return normalized;
    }
    void restore() throws Exception {
        try { Tasks.await(user().getIdToken(false), 30, TimeUnit.SECONDS); }
        catch (Exception e) { throw readable(e); }
    }
    JSONObject event(String eventId) throws Exception {
        user();
        DataSnapshot snapshot = Tasks.await(eventos.child(eventId).get(), 30, TimeUnit.SECONDS);
        if (!snapshot.exists()) throw new Exception("Esta boda todavía no está disponible. Consulta a los anfitriones.");
        return json(snapshot);
    }
    private DatabaseReference album(String eventId) throws Exception { return albumes.child(eventId).child(user().getUid()); }
    boolean hasConsent(String eventId, String version) throws Exception {
        return version.equals(Tasks.await(album(eventId).child("version").get(), 30, TimeUnit.SECONDS).getValue(String.class));
    }
    void acceptTerms(String eventId, String version) throws Exception {
        // Comprobar si ya se aceptó esta versión antes de crear el consentimiento.
        DataSnapshot existing = Tasks.await(album(eventId).get(), 30, TimeUnit.SECONDS);
        if (version.equals(existing.child("version").getValue(String.class))) return;
        mutate(album(eventId), false, current -> {
            if (current.getValue() != null) {
                if (version.equals(current.child("version").getValue(String.class))) return;
                throw new Exception("Hay nuevos términos. Consulta a los anfitriones.");
            }
            Map<String, Object> data = new HashMap<>();
            data.put("version", version); data.put("acceptedAt", ServerValue.TIMESTAMP); data.put("photoCount", 0);
            current.setValue(data);
        });
    }
    void upload(String eventId, String message, String imageBase64) throws Exception {
        String name = profileName();
        if (name.isEmpty()) throw new Exception("Completa el nombre de tu cuenta antes de publicar.");
        DatabaseReference reference = album(eventId);
        Tasks.await(reference.get(), 30, TimeUnit.SECONDS);
        mutate(reference, true, current -> {
            if (current.getValue() == null) throw new Exception("Acepta los términos antes de compartir tu foto.");
            Long previous = current.child("photoCount").getValue(Long.class);
            long count = previous == null ? 0 : previous;
            if (count >= 10) throw new Exception("Ya compartiste tus 10 recuerdos para esta boda. ¡Gracias!");
            Map<String, Object> photo = new HashMap<>();
            // Copia del nombre del perfil para que el mural no necesite leer los correos.
            photo.put("author", name); photo.put("message", message);
            photo.put("imageBase64", imageBase64); photo.put("createdAt", ServerValue.TIMESTAMP);
            current.child("publicaciones").child(Long.toString(count + 1)).setValue(photo);
            current.child("photoCount").setValue(count + 1);
        });
    }
    private interface Mutation { void apply(MutableData current) throws Exception; }
    private void mutate(DatabaseReference reference, boolean requireExisting, Mutation mutation) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        Exception[] failure = new Exception[1];
        reference.runTransaction(new Transaction.Handler() {
            @Override public Transaction.Result doTransaction(MutableData current) {
                failure[0] = null;
                // El primer valor local puede ser null aunque get() haya leído el servidor.
                // Devolver success permite que Firebase compare y reintente con el nodo real.
                if (requireExisting && current.getValue() == null) return Transaction.success(current);
                try { mutation.apply(current); return Transaction.success(current); }
                catch (Exception e) { failure[0] = e; return Transaction.abort(); }
            }
            @Override public void onComplete(DatabaseError error, boolean committed, DataSnapshot snapshot) {
                if (error != null) failure[0] = new Exception(error.getCode() == DatabaseError.PERMISSION_DENIED
                        ? "No tienes acceso. Revisa el consentimiento y las reglas del evento." : "No se pudo guardar. Revisa tu conexión.");
                else if (!committed && failure[0] == null) failure[0] = new Exception("No se pudo completar el envío.");
                else if (requireExisting && committed && (snapshot == null || !snapshot.exists()))
                    failure[0] = new Exception("Acepta los términos antes de compartir tu foto.");
                done.countDown();
            }
        }, false);
        if (!done.await(40, TimeUnit.SECONDS)) throw new Exception("La conexión está tardando. Comprueba Internet y el estado del envío antes de repetirlo.");
        if (failure[0] != null) throw failure[0];
    }
    void resetPassword(String email) throws Exception {
        try { Tasks.await(auth.sendPasswordResetEmail(email), 30, TimeUnit.SECONDS); }
        catch (Exception e) { throw readable(e); }
    }
    void signOut() { auth.signOut(); }
    static String string(JSONObject fields, String field) { return fields.optString(field, ""); }
    @SuppressWarnings("unchecked")
    private static JSONObject json(DataSnapshot snapshot) {
        Object value = snapshot.getValue();
        return value instanceof Map ? new JSONObject((Map<String, Object>) value) : new JSONObject();
    }
    private static Exception readable(Exception failure) {
        Throwable error = failure;
        while (error.getCause() != null) error = error.getCause();
        if (error instanceof FirebaseAuthException) {
            String code = ((FirebaseAuthException) error).getErrorCode();
            if (code.equals("ERROR_EMAIL_ALREADY_IN_USE")) return new Exception("Este correo ya tiene cuenta. Inicia sesión.");
            if (code.equals("ERROR_WEAK_PASSWORD")) return new Exception("La contraseña debe tener al menos 6 caracteres.");
            if (code.equals("ERROR_TOO_MANY_REQUESTS")) return new Exception("Espera un momento antes de volver a intentar.");
            return new Exception("Revisa tu correo y contraseña.");
        }
        return new Exception("No pudimos completar la conexión con Firebase. Revisa Internet y las reglas de la base de datos.");
    }
}
