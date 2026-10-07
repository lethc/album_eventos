package com.eduardo.album_eventos;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Base64;
import java.io.*;

final class PhotoProcessor {
    static final int MAX_JPEG_BYTES = 180000;
    static Bitmap read(Context context, Uri uri) throws Exception {
        File input = new File(context.getCacheDir(), "photo_input.jpg");
        try (InputStream source = context.getContentResolver().openInputStream(uri);
             FileOutputStream target = new FileOutputStream(input)) {
            if (source == null) throw new IOException("No se pudo abrir la imagen.");
            byte[] buffer = new byte[8192]; int n, total = 0;
            while ((n = source.read(buffer)) != -1) {
                total += n;
                if (total > 30 * 1024 * 1024) throw new IOException("Elige una foto menor de 30 MB.");
                target.write(buffer, 0, n);
            }
        }
        try {
            BitmapFactory.Options options = new BitmapFactory.Options(); options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(input.getAbsolutePath(), options);
            if (options.outWidth <= 0) throw new IOException("Este archivo no es una imagen compatible.");
            int sample = 1;
            while (Math.max(options.outWidth, options.outHeight) / sample > 2400) sample *= 2;
            options.inSampleSize = sample; options.inJustDecodeBounds = false;
            Bitmap bitmap = BitmapFactory.decodeFile(input.getAbsolutePath(), options);
            if (bitmap == null) throw new IOException("No se pudo leer la fotografía.");
            Matrix matrix = new Matrix();
            try {
                int orientation = new ExifInterface(input.getAbsolutePath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
                switch (orientation) {
                    case 2: matrix.setScale(-1, 1); break;
                    case 3: matrix.setRotate(180); break;
                    case 4: matrix.setScale(1, -1); break;
                    case 5: matrix.setRotate(90); matrix.postScale(-1, 1); break;
                    case 6: matrix.setRotate(90); break;
                    case 7: matrix.setRotate(-90); matrix.postScale(-1, 1); break;
                    case 8: matrix.setRotate(-90); break;
                    default: break;
                }
            } catch (IOException ignored) { /* JPEG sin EXIF o formato seleccionado diferente. */ }
            if (!matrix.isIdentity()) {
                Bitmap oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                if (oriented != bitmap) bitmap.recycle(); bitmap = oriented;
            }
            float scale = Math.min(1f, 1200f / Math.max(bitmap.getWidth(), bitmap.getHeight()));
            if (scale < 1) {
                Bitmap resized = Bitmap.createScaledBitmap(bitmap, Math.max(1, Math.round(bitmap.getWidth() * scale)),
                        Math.max(1, Math.round(bitmap.getHeight() * scale)), true);
                if (resized != bitmap) bitmap.recycle(); bitmap = resized;
            }
            return bitmap;
        } finally { input.delete(); }
    }
    static String encode(Bitmap bitmap) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Bitmap current = bitmap;
        try {
            for (int step = 0; step < 8; step++) {
                for (int quality = 85; quality >= 25; quality -= 10) {
                    bytes.reset(); current.compress(Bitmap.CompressFormat.JPEG, quality, bytes);
                    if (bytes.size() <= MAX_JPEG_BYTES) return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP);
                }
                Bitmap smaller = Bitmap.createScaledBitmap(current, Math.max(1, current.getWidth() * 4 / 5), Math.max(1, current.getHeight() * 4 / 5), true);
                if (current != bitmap && smaller != current) current.recycle(); current = smaller;
            }
            throw new IOException("No se pudo preparar esta imagen. Elige otra fotografía.");
        } finally { if (current != bitmap) current.recycle(); }
    }
}
