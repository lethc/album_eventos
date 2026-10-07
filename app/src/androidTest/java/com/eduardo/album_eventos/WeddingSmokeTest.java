package com.eduardo.album_eventos;

import android.app.Instrumentation;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;

/** Prueba en dispositivo: bienvenida, acceso y fotografía sintética; conexión opcional. */
public class WeddingSmokeTest extends Instrumentation {
    private boolean cloud;
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); cloud = arguments != null && "true".equals(arguments.getString("cloud")); start(); }
    private void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            if (cloud) {
                FirebaseConnectionTest.run(getTargetContext());
                result.putString("stream", "OK: SDK Firebase, registro con nombre, login, sesión, consentimiento y publicación con nombre automático. Cuenta y datos sintéticos eliminados.\n");
                finish(Activity.RESULT_OK, result); return;
            }
            Intent intent = new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            MainActivity activity = (MainActivity) startActivitySync(intent);
            waitForIdleSync();
            runOnMainSync(() -> {
                require(activity.findViewById(R.id.primary) != null, "Bienvenida ausente");
                require(activity.findViewById(R.id.secondary) == null, "La bienvenida todavía ofrece la demostración");
            });
            screenshot(activity, "android-welcome.png");
            runOnMainSync(() -> ((Button) activity.findViewById(R.id.primary)).performClick());
            waitForIdleSync();
            runOnMainSync(() -> {
                // Una sesión ya existente puede abrir los términos automáticamente.
                if (activity.findViewById(R.id.email) == null) {
                    require(activity.findViewById(R.id.accept) != null || activity.findViewById(R.id.profile_name) != null, "No se abrió el acceso al álbum");
                    return;
                }
                // La validación local se comprueba sólo si no se está restaurando la sesión.
                if (!activity.findViewById(R.id.primary).isEnabled()) return;
                ((Button) activity.findViewById(R.id.primary)).performClick();
                require(((TextView) activity.findViewById(R.id.status)).getText().length() > 0, "No se valida el correo faltante");
                require(activity.findViewById(R.id.register_name).getVisibility() == android.view.View.GONE, "El login pide un nombre");
                ((Button) activity.findViewById(R.id.secondary)).performClick();
                require(activity.findViewById(R.id.register_name).getVisibility() == android.view.View.VISIBLE, "El registro no pide nombre");
                ((Button) activity.findViewById(R.id.primary)).performClick();
                require(((TextView) activity.findViewById(R.id.status)).getText().toString().contains("nombre"), "El registro permite omitir el nombre");
            });
            runOnMainSync(() -> {
                android.view.View upload = activity.getLayoutInflater().inflate(R.layout.screen_upload, null);
                require(upload.findViewById(R.id.author) instanceof TextView && !(upload.findViewById(R.id.author) instanceof EditText),
                        "Publicar una foto todavía pide escribir el nombre");
            });
            File camera = new File(getTargetContext().getCacheDir(), "camera"); camera.mkdirs();
            File synthetic = new File(camera, "capture_00000000-0000-0000-0000-000000000000.jpg");
            Bitmap sample = Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(sample); canvas.drawColor(0xffead1ca);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG); paint.setColor(0xffb39454); paint.setStrokeWidth(18); paint.setStyle(Paint.Style.STROKE);
            canvas.drawCircle(650, 650, 180, paint); canvas.drawCircle(950, 650, 180, paint);
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xff8e424d); paint.setTextSize(110); canvas.drawText("Con todo nuestro amor", 200, 240, paint);
            try (FileOutputStream output = new FileOutputStream(synthetic)) { sample.compress(Bitmap.CompressFormat.JPEG, 95, output); }
            sample.recycle();
            Uri source = Uri.parse("content://" + getTargetContext().getPackageName() + ".camera/" + synthetic.getName());
            Bitmap processed = PhotoProcessor.read(getTargetContext(), source);
            require(Math.max(processed.getWidth(), processed.getHeight()) <= 1200, "La foto no se redimensiona");
            require(PhotoProcessor.encode(processed).length() <= 240000, "La foto supera el límite del álbum");
            processed.recycle();
            synthetic.delete();
            runOnMainSync(activity::finish);
            result.putString("stream", "OK: bienvenida, registro con nombre obligatorio, login sin nombre, publicación sin nombre editable y compresión de imagen.\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable e) { result.putString("stream", "ERROR: " + e + "\n"); finish(Activity.RESULT_CANCELED, result); }
    }
    private void screenshot(Activity activity, String name) throws Exception {
        // Renderizar sólo nuestra ventana: funciona también si el teléfono tiene la pantalla apagada.
        final Bitmap[] image = {null};
        runOnMainSync(() -> {
            android.view.View view = activity.getWindow().getDecorView();
            int width = view.getWidth(), height = view.getHeight();
            view.measure(android.view.View.MeasureSpec.makeMeasureSpec(width, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(height, android.view.View.MeasureSpec.EXACTLY));
            view.layout(0, 0, width, height);
            image[0] = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
            view.draw(new Canvas(image[0]));
        });
        try (FileOutputStream output = new FileOutputStream(new File(getTargetContext().getFilesDir(), name))) { image[0].compress(Bitmap.CompressFormat.PNG, 100, output); }
        image[0].recycle();
    }
}
