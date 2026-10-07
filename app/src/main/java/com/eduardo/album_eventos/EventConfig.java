package com.eduardo.album_eventos;

import android.content.Context;
import org.json.JSONObject;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class EventConfig {
    final String apiKey, projectId, databaseURL, defaultEvent, coupleNames, eventDate, termsVersion;
    EventConfig(Context context) {
        try (InputStream stream = context.getAssets().open("firebase-config.json")) {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int n;
            while ((n = stream.read(buffer)) != -1) bytes.write(buffer, 0, n);
            JSONObject json = new JSONObject(bytes.toString(StandardCharsets.UTF_8.name()));
            apiKey = json.optString("apiKey");
            projectId = json.optString("projectId");
            databaseURL = json.optString("databaseURL");
            defaultEvent = json.optString("eventId", "boda-demo");
            coupleNames = json.optString("coupleNames", "Nuestra boda");
            eventDate = json.optString("eventDate", "Un día para recordar");
            termsVersion = json.optString("termsVersion", "2026-10-07");
        } catch (Exception e) { throw new IllegalStateException("Configuración no válida", e); }
    }
    boolean isReady() { return !apiKey.isEmpty() && !projectId.isEmpty() && !databaseURL.isEmpty(); }
}
