package com.eduardo.album_eventos;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Patterns;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.*;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int PICK_PHOTO = 101, TAKE_PHOTO = 102;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private EventConfig config;
    private FirebaseRepository firebase;
    private String screen = "welcome", eventId, coupleNames, eventDate, termsVersion;
    private String accountName = "", message = "";
    private String hostContact = "Consulta a los anfitriones de la boda", retention = "Durante la demostración no se guardan datos en la nube";
    private boolean demo, registering, busy;
    private Bitmap photo;
    private Uri cameraUri;
    private int revision;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        // Desde Android 16 el sistema ya no llama a onBackPressed().
        if (android.os.Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::goBack);
        config = new EventConfig(this);
        firebase = new FirebaseRepository(config);
        getSharedPreferences("session", MODE_PRIVATE).edit().clear().apply();
        eventId = config.defaultEvent; coupleNames = config.coupleNames;
        eventDate = config.eventDate; termsVersion = config.termsVersion;
        if (state != null) {
            screen = state.getString("screen", "welcome"); eventId = state.getString("event", eventId);
            coupleNames = state.getString("couple", coupleNames); eventDate = state.getString("date", eventDate);
            termsVersion = state.getString("version", termsVersion); demo = state.getBoolean("demo");
            registering = state.getBoolean("registering"); accountName = state.getString("accountName", ""); message = state.getString("message", "");
            hostContact = state.getString("contact", hostContact); retention = state.getString("retention", retention);
            String capture = state.getString("capture"); if (capture != null) cameraUri = Uri.parse(capture);
            if (state.getBoolean("photo")) photo = BitmapFactory.decodeFile(selectedFile().getAbsolutePath());
        } else readLink(getIntent());
        // Una pantalla guardada por una versión anterior aún puede carecer del nombre.
        boolean missingProfile = !demo && !screen.equals("welcome") && !screen.equals("auth") && accountName.isEmpty();
        if (missingProfile) screen = "auth";
        render();
        if (missingProfile && config.isReady() && firebase.hasSession()) restoreSession();
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (busy) { new AlertDialog.Builder(this).setMessage("Termina el envío actual y vuelve a abrir la invitación.").setPositiveButton("Entendido", null).show(); return; }
        rememberDraft(); setIntent(intent); readLink(intent); demo = false; screen = "welcome"; revision++; render();
    }
    private void readLink(Intent intent) {
        Uri uri = intent.getData();
        if (uri == null || !"bodaalbum".equals(uri.getScheme()) || !"event".equals(uri.getHost())) return;
        String candidate = uri.getLastPathSegment();
        if (candidate != null && candidate.matches("[A-Za-z0-9_-]{1,64}")) {
            eventId = candidate; coupleNames = config.coupleNames; eventDate = config.eventDate;
            photo = null; accountName = ""; message = ""; selectedFile().delete();
        }
    }
    private void rememberDraft() {
        if (screen.equals("upload") && findViewById(R.id.message) != null) {
            message = ((EditText) findViewById(R.id.message)).getText().toString();
        }
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        rememberDraft(); state.putString("screen", screen); state.putString("event", eventId);
        state.putString("couple", coupleNames); state.putString("date", eventDate); state.putString("version", termsVersion);
        state.putString("contact", hostContact); state.putString("retention", retention);
        state.putBoolean("demo", demo); state.putBoolean("registering", registering);
        state.putString("accountName", accountName); state.putString("message", message); state.putBoolean("photo", photo != null);
        if (cameraUri != null) state.putString("capture", cameraUri.toString());
        super.onSaveInstanceState(state);
    }
    private void render() {
        int layout = screen.equals("auth") ? R.layout.screen_auth : screen.equals("profile") ? R.layout.screen_profile : screen.equals("terms") ? R.layout.screen_terms :
                screen.equals("upload") ? R.layout.screen_upload : screen.equals("success") ? R.layout.screen_success : R.layout.screen_welcome;
        setContentView(layout); revision++;
        View content = findViewById(R.id.content);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            content.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom); return insets;
            });
        } else {
            content.setOnApplyWindowInsetsListener((view, insets) -> {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom()); return insets;
            });
        }
        content.requestApplyInsets();
        TextView names = findViewById(R.id.couple); if (names != null) names.setText(coupleNames);
        TextView date = findViewById(R.id.event_date); if (date != null) date.setText(eventDate);
        TextView badge = findViewById(R.id.demo_badge); if (badge != null) badge.setVisibility(demo ? View.VISIBLE : View.GONE);
        switch (screen) {
            case "welcome":
                findViewById(R.id.primary).setOnClickListener(v -> {
                    demo = false; screen = "auth"; render();
                    if (config.isReady() && firebase.hasSession()) restoreSession();
                });
                break;
            case "auth": bindAuth(); break;
            case "profile":
                findViewById(R.id.primary).setOnClickListener(v -> {
                    String name = ((EditText) findViewById(R.id.profile_name)).getText().toString().trim();
                    if (name.isEmpty()) { status("Escribe tu nombre para completar la cuenta."); return; }
                    runTask(() -> { firebase.saveName(name); return firebase.profileName(); }, result -> {
                        accountName = (String) result; screen = "terms"; render();
                    });
                });
                findViewById(R.id.secondary).setOnClickListener(v -> logout());
                break;
            case "terms":
                ((TextView) findViewById(R.id.terms_version)).setText("Consentimiento · versión " + termsVersion);
                ((TextView) findViewById(R.id.event_policy)).setText("Contacto y retirada de fotografías: " + hostContact + "\n\nConservación del álbum: " + retention);
                CheckBox checkbox = findViewById(R.id.accept);
                findViewById(R.id.primary).setEnabled(false);
                checkbox.setOnCheckedChangeListener((button, checked) -> findViewById(R.id.primary).setEnabled(checked));
                findViewById(R.id.primary).setOnClickListener(v -> {
                    if (demo) { screen = "upload"; render(); }
                    else runTask(() -> { firebase.acceptTerms(eventId, termsVersion); return null; }, result -> { screen = "upload"; render(); });
                });
                findViewById(R.id.secondary).setOnClickListener(v -> logout());
                break;
            case "upload":
                ((TextView) findViewById(R.id.author)).setText("Compartirás tu recuerdo como " + accountName);
                ((EditText) findViewById(R.id.message)).setText(message);
                if (photo != null) {
                    ((ImageView) findViewById(R.id.photo)).setImageBitmap(photo);
                    findViewById(R.id.photo_placeholder).setVisibility(View.GONE);
                }
                findViewById(R.id.gallery).setOnClickListener(v -> choosePhoto());
                findViewById(R.id.camera).setOnClickListener(v -> takePhoto());
                findViewById(R.id.primary).setOnClickListener(v -> publish());
                findViewById(R.id.secondary).setOnClickListener(v -> logout());
                findViewById(R.id.privacy).setOnClickListener(v -> new AlertDialog.Builder(this)
                        .setTitle("Tus recuerdos, con cuidado")
                        .setMessage(R.string.privacy_details).setPositiveButton("Entendido", null).show());
                break;
            case "success":
                if (demo) ((TextView) findViewById(R.id.success_description)).setText("Esta fue una demostración. La fotografía no se envió a Firebase ni al mural.");
                findViewById(R.id.primary).setOnClickListener(v -> { screen = "upload"; render(); });
                findViewById(R.id.secondary).setOnClickListener(v -> logout());
                break;
            default: break;
        }
    }
    private void bindAuth() {
        ((TextView) findViewById(R.id.auth_title)).setText(registering ? "Sé parte del álbum" : "Qué alegría verte");
        ((Button) findViewById(R.id.primary)).setText(registering ? "Crear mi cuenta" : "Entrar al álbum");
        ((Button) findViewById(R.id.secondary)).setText(registering ? "Ya tengo una cuenta" : "Soy nuevo · Crear cuenta");
        findViewById(R.id.confirm_password).setVisibility(registering ? View.VISIBLE : View.GONE);
        findViewById(R.id.register_name).setVisibility(registering ? View.VISIBLE : View.GONE);
        findViewById(R.id.register_name_spacing).setVisibility(registering ? View.VISIBLE : View.GONE);
        if (!config.isReady()) status("Los anfitriones aún deben conectar Firebase para habilitar el acceso al álbum.");
        findViewById(R.id.primary).setEnabled(config.isReady());
        findViewById(R.id.primary).setOnClickListener(v -> {
            String email = ((EditText) findViewById(R.id.email)).getText().toString().trim();
            String password = ((EditText) findViewById(R.id.password)).getText().toString();
            String name = ((EditText) findViewById(R.id.register_name)).getText().toString().trim();
            if (registering && name.isEmpty()) { status("Escribe tu nombre para crear la cuenta."); return; }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { status("Escribe un correo válido."); return; }
            if (password.length() < 6) { status("La contraseña debe tener al menos 6 caracteres."); return; }
            if (registering && !password.equals(((EditText) findViewById(R.id.confirm_password)).getText().toString())) { status("Las contraseñas no coinciden."); return; }
            boolean create = registering;
            runTask(() -> { firebase.authenticate(email, password, create, name); return loadAccess(); }, this::openTerms);
        });
        findViewById(R.id.secondary).setOnClickListener(v -> { registering = !registering; render(); });
        findViewById(R.id.forgot).setOnClickListener(v -> {
            if (!config.isReady()) { status("Firebase todavía no está configurado."); return; }
            String email = ((EditText) findViewById(R.id.email)).getText().toString().trim();
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { status("Primero escribe tu correo."); return; }
            runTask(() -> { firebase.resetPassword(email); return null; }, result -> status("Si el correo está registrado, recibirás instrucciones para recuperar el acceso."));
        });
        findViewById(R.id.back).setOnClickListener(v -> { screen = "welcome"; render(); });
    }
    private JSONObject loadAccess() throws Exception {
        JSONObject event = firebase.event(eventId);
        event.put("profileName", firebase.profileName());
        return event;
    }
    private void restoreSession() { runTask(() -> { firebase.restore(); return loadAccess(); }, this::openTerms); }
    private void openTerms(Object value) {
        JSONObject fields = (JSONObject) value;
        String names = FirebaseRepository.string(fields, "coupleNames"), date = FirebaseRepository.string(fields, "eventDate");
        if (!names.isEmpty()) coupleNames = names;
        if (!date.isEmpty()) eventDate = date;
        String version = FirebaseRepository.string(fields, "termsVersion");
        String contact = FirebaseRepository.string(fields, "hostContact"), retentionPolicy = FirebaseRepository.string(fields, "retention");
        if (contact.isEmpty() || retentionPolicy.isEmpty()) { status("Los anfitriones aún deben indicar un contacto y el plazo de conservación del álbum."); return; }
        // No se aceptan versiones que no correspondan al texto incluido en esta APK.
        if (!version.equals(config.termsVersion)) { status("Hay nuevos términos. Solicita a los anfitriones la versión actual de la aplicación."); return; }
        hostContact = contact; retention = retentionPolicy; termsVersion = version;
        accountName = fields.optString("profileName", "");
        screen = accountName.isEmpty() ? "profile" : "terms"; render();
    }
    private void logout() {
        firebase.signOut(); demo = false; photo = null; accountName = ""; message = ""; selectedFile().delete();
        screen = "welcome"; render();
    }
    private void choosePhoto() {
        rememberDraft();
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivityForResult(intent, PICK_PHOTO); }
        catch (android.content.ActivityNotFoundException e) { status("No encontramos una galería en tu dispositivo."); }
    }
    private void takePhoto() {
        rememberDraft();
        try {
            File directory = new File(getCacheDir(), "camera"); if (!directory.exists() && !directory.mkdirs()) throw new java.io.IOException();
            File file = new File(directory, "capture_" + UUID.randomUUID() + ".jpg");
            if (!file.createNewFile()) throw new java.io.IOException();
            cameraUri = Uri.parse("content://" + getPackageName() + ".camera/" + file.getName());
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, cameraUri);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.setClipData(ClipData.newRawUri("Fotografía", cameraUri));
            startActivityForResult(intent, TAKE_PHOTO);
        } catch (Exception e) { cleanupCamera(); status("No pudimos abrir la cámara. Prueba seleccionar una foto de tu galería."); }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_PHOTO && request != TAKE_PHOTO) return;
        Uri source = request == TAKE_PHOTO ? cameraUri : data == null ? null : data.getData();
        if (result != RESULT_OK || source == null) { if (request == TAKE_PHOTO) cleanupCamera(); return; }
        if (!screen.equals("upload")) { screen = "upload"; render(); }
        runTask(() -> {
            try {
                Bitmap image = PhotoProcessor.read(this, source);
                try (FileOutputStream output = new FileOutputStream(selectedFile())) { image.compress(Bitmap.CompressFormat.JPEG, 90, output); }
                return image;
            } finally { if (request == TAKE_PHOTO) cleanupCamera(); }
        }, resultBitmap -> { photo = (Bitmap) resultBitmap; render(); });
    }
    private File selectedFile() { return new File(getCacheDir(), "selected.jpg"); }
    private void cleanupCamera() {
        if (cameraUri != null) {
            revokeUriPermission(cameraUri, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            new File(new File(getCacheDir(), "camera"), cameraUri.getLastPathSegment()).delete(); cameraUri = null;
        }
    }
    private void publish() {
        rememberDraft();
        if (photo == null) { status("Elige una foto o captura este momento con tu cámara."); return; }
        message = message.trim();
        if (message.isEmpty()) { status("Escribe unas palabras para los novios."); return; }
        Bitmap image = photo; String text = message, event = eventId;
        runTask(() -> {
            String encoded = PhotoProcessor.encode(image);
            if (!demo) firebase.upload(event, text, encoded);
            return null;
        }, result -> {
            photo = null; message = ""; selectedFile().delete(); screen = "success"; render();
        });
    }
    private interface Work { Object run() throws Exception; }
    private interface Done { void accept(Object result); }
    private void runTask(Work work, Done done) {
        if (busy) return;
        busy = true; int generation = revision;
        findViewById(R.id.progress).setVisibility(View.VISIBLE);
        enableInputs((ViewGroup) findViewById(R.id.content), false);
        status("");
        worker.execute(() -> {
            Object result = null; Exception failure = null;
            try { result = work.run(); } catch (Exception e) { failure = e; }
            Object finalResult = result; Exception error = failure;
            runOnUiThread(() -> {
                busy = false;
                if (isDestroyed() || generation != revision) return;
                findViewById(R.id.progress).setVisibility(View.GONE);
                enableInputs((ViewGroup) findViewById(R.id.content), true);
                if (error == null) done.accept(finalResult);
                else status(explain(error));
            });
        });
    }
    /** Los avisos propios son Exception; los de Android y Firebase llegan en inglés y no se muestran. */
    static String explain(Exception error) {
        if (error instanceof java.io.IOException) return "Revisa tu conexión o el archivo seleccionado y vuelve a intentar.";
        if (error.getClass() == Exception.class) return error.getMessage();
        return "La conexión está tardando. Revisa Internet y vuelve a intentar.";
    }
    private void enableInputs(ViewGroup group, boolean enabled) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View view = group.getChildAt(i);
            if (view instanceof ViewGroup) enableInputs((ViewGroup) view, enabled);
            if (view instanceof Button || view instanceof EditText || view instanceof CheckBox) view.setEnabled(enabled);
        }
        if (enabled && screen.equals("terms")) findViewById(R.id.primary).setEnabled(((CheckBox) findViewById(R.id.accept)).isChecked());
        if (enabled && screen.equals("auth") && !config.isReady()) findViewById(R.id.primary).setEnabled(false);
    }
    private void status(String text) {
        TextView status = findViewById(R.id.status); if (status == null) return;
        status.setText(text == null ? "No pudimos completar la solicitud." : text);
        status.setVisibility(text == null || !text.isEmpty() ? View.VISIBLE : View.GONE);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        // El aviso queda al final de la pantalla: hay que bajar para que se vea.
        if (status.getVisibility() == View.VISIBLE) status.post(() ->
                status.requestRectangleOnScreen(new android.graphics.Rect(0, 0, status.getWidth(), status.getHeight())));
    }
    // Sólo hasta Android 15; en los siguientes responde el aviso registrado en onCreate.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed() { goBack(); }
    private void goBack() {
        if (busy) return;
        if (screen.equals("auth")) { screen = "welcome"; render(); }
        else if (screen.equals("welcome")) finish();
        else new AlertDialog.Builder(this).setMessage("¿Quieres salir del álbum y cerrar tu sesión?")
                    .setPositiveButton("Salir", (dialog, which) -> logout()).setNegativeButton("Seguir aquí", null).show();
    }
    @Override protected void onDestroy() { worker.shutdown(); super.onDestroy(); }
}
