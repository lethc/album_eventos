package com.eduardo.album_eventos;

import static org.junit.Assert.*;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;

/** Las pantallas en la computadora, sin teléfono y sin conectar con Firebase. */
@RunWith(RobolectricTestRunner.class)
public class PantallasTest {
    private ActivityController<MainActivity> control;

    /** Clave y base de datos falsas: ninguna prueba puede llegar al proyecto real. */
    @Before public void firebaseFalso() {
        Context app = RuntimeEnvironment.getApplication();
        for (FirebaseApp anterior : FirebaseApp.getApps(app)) anterior.delete();
        FirebaseApp.initializeApp(app, new FirebaseOptions.Builder().setApplicationId("1:1:android:1").setApiKey("prueba")
                .setProjectId(new EventConfig(app).projectId).setDatabaseUrl("http://127.0.0.1:9?ns=prueba").build());
    }
    @After public void cerrar() { if (control != null) control.pause().stop().destroy(); }

    private MainActivity abrir(String pantalla, Bundle estado) {
        estado.putString("screen", pantalla);
        control = Robolectric.buildActivity(MainActivity.class).create(estado).start().resume().visible();
        return control.get();
    }
    private static Bundle invitada() {
        Bundle estado = new Bundle();
        estado.putString("accountName", "Lucía");
        return estado;
    }
    private static String texto(MainActivity pantalla, int id) { return ((TextView) pantalla.findViewById(id)).getText().toString(); }
    private static void escribir(MainActivity pantalla, int id, String valor) { ((EditText) pantalla.findViewById(id)).setText(valor); }

    private static void guardar(MainActivity pantalla, String nombre) throws Exception {
        String carpeta = System.getProperty("capturas");
        if (carpeta == null) return;
        ((ViewGroup) pantalla.findViewById(R.id.content)).getChildAt(0).setVerticalScrollBarEnabled(false);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        View vista = pantalla.getWindow().getDecorView();
        Bitmap imagen = Bitmap.createBitmap(vista.getWidth(), vista.getHeight(), Bitmap.Config.ARGB_8888);
        vista.draw(new Canvas(imagen));
        try (FileOutputStream salida = new FileOutputStream(new File(carpeta, nombre + ".png"))) { imagen.compress(Bitmap.CompressFormat.PNG, 100, salida); }
    }

    @Test public void laBienvenidaAbreElAcceso() throws Exception {
        MainActivity pantalla = abrir("welcome", new Bundle());
        guardar(pantalla, "bienvenida");
        pantalla.findViewById(R.id.primary).performClick();
        assertNotNull(pantalla.findViewById(R.id.email));
        assertEquals("El login no pide el nombre", View.GONE, pantalla.findViewById(R.id.register_name).getVisibility());
    }

    @Test public void elRegistroPideNombreYContrasenasIguales() throws Exception {
        MainActivity pantalla = abrir("auth", new Bundle());
        pantalla.findViewById(R.id.secondary).performClick();
        assertEquals("Crear mi cuenta", texto(pantalla, R.id.primary));
        guardar(pantalla, "registro");
        pantalla.findViewById(R.id.primary).performClick();
        assertTrue(texto(pantalla, R.id.status).contains("nombre"));
        escribir(pantalla, R.id.register_name, "Lucía");
        escribir(pantalla, R.id.email, "no-es-un-correo");
        pantalla.findViewById(R.id.primary).performClick();
        assertTrue(texto(pantalla, R.id.status).contains("correo"));
        escribir(pantalla, R.id.email, "lucia@example.com");
        escribir(pantalla, R.id.password, "recuerdo1");
        escribir(pantalla, R.id.confirm_password, "recuerdo2");
        pantalla.findViewById(R.id.primary).performClick();
        assertTrue(texto(pantalla, R.id.status).contains("no coinciden"));
    }

    @Test public void hayQueAceptarLosTerminos() throws Exception {
        MainActivity pantalla = abrir("terms", invitada());
        guardar(pantalla, "terminos");
        Button seguir = pantalla.findViewById(R.id.primary);
        assertFalse(seguir.isEnabled());
        ((CheckBox) pantalla.findViewById(R.id.accept)).setChecked(true);
        assertTrue(seguir.isEnabled());
    }

    @Test public void publicarNecesitaFotoYMensaje() throws Exception {
        MainActivity pantalla = abrir("upload", invitada());
        assertTrue(texto(pantalla, R.id.author).contains("Lucía"));
        pantalla.findViewById(R.id.primary).performClick();
        assertTrue(texto(pantalla, R.id.status).contains("foto"));
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS);
        View aviso = pantalla.findViewById(R.id.status);
        Rect visible = new Rect();
        assertTrue("El aviso no se ve", aviso.getGlobalVisibleRect(visible));
        assertEquals("El aviso se ve cortado", aviso.getHeight(), visible.height());
    }

    @Test public void unaFotoElegidaSeVeAlVolver() throws Exception {
        File elegida = new File(RuntimeEnvironment.getApplication().getCacheDir(), "selected.jpg");
        try (InputStream entrada = getClass().getResourceAsStream("/recuerdo.jpg"); FileOutputStream salida = new FileOutputStream(elegida)) { entrada.transferTo(salida); }
        assertNotNull(BitmapFactory.decodeFile(elegida.getPath()));
        Bundle estado = invitada();
        estado.putBoolean("photo", true);
        estado.putString("message", "Que nunca les falten motivos para bailar juntos.");
        MainActivity pantalla = abrir("upload", estado);
        assertEquals(View.GONE, pantalla.findViewById(R.id.photo_placeholder).getVisibility());
        guardar(pantalla, "publicar");
    }

    @Test public void elEnvioTerminadoLoConfirma() throws Exception {
        MainActivity pantalla = abrir("success", invitada());
        guardar(pantalla, "enviado");
        pantalla.findViewById(R.id.primary).performClick();
        assertNotNull(pantalla.findViewById(R.id.message));
    }

    @Test public void atrasVuelveALaBienvenidaYLuegoCierra() {
        MainActivity pantalla = abrir("auth", new Bundle());
        pantalla.onBackPressed();
        assertNull(pantalla.findViewById(R.id.email));
        assertFalse(pantalla.isFinishing());
        pantalla.onBackPressed();
        assertTrue(pantalla.isFinishing());
    }

    @Test public void losErroresInternosNoSeMuestranEnIngles() {
        assertEquals("Este correo ya tiene cuenta. Inicia sesión.", MainActivity.explain(new Exception("Este correo ya tiene cuenta. Inicia sesión.")));
        assertTrue(MainActivity.explain(new TimeoutException("Timed out waiting for Task")).contains("Revisa Internet"));
        assertTrue(MainActivity.explain(new ExecutionException(new Exception("Client is offline"))).contains("Revisa Internet"));
    }

    @Test public void elQrAbreLaBienvenidaDelEvento() {
        Intent enlace = new Intent(Intent.ACTION_VIEW, Uri.parse("bodaalbum://event/otra-boda"));
        control = Robolectric.buildActivity(MainActivity.class, enlace).setup();
        Bundle estado = new Bundle();
        control.saveInstanceState(estado);
        assertEquals("otra-boda", estado.getString("event"));
        assertEquals("welcome", estado.getString("screen"));
    }
}
