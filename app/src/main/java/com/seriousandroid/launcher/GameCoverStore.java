package com.seriousandroid.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.AtomicFile;
import com.seriousandroid.GameVariant;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Carátulas aportadas por el usuario. No se distribuye arte comercial con el port. */
final class GameCoverStore {
    private static final int MAX_EDGE = 768;
    private static final int MAX_SOURCE_EDGE = 16000;
    private GameCoverStore() {}

    private static File path(Context context, GameVariant game) {
        return new File(context.getFilesDir(), "cover-" + game.id + ".png");
    }

    static Bitmap read(Context context, GameVariant game) {
        AtomicFile file = new AtomicFile(path(context, game));
        try (InputStream in = file.openRead()) { return BitmapFactory.decodeStream(in); }
        catch (IOException e) { return null; }
    }

    static void importCover(Context context, GameVariant game, Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("Image unavailable");
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || bounds.outWidth > MAX_SOURCE_EDGE
                || bounds.outHeight > MAX_SOURCE_EDGE) throw new IOException("Invalid image dimensions");
        BitmapFactory.Options options = new BitmapFactory.Options();
        int longest = Math.max(bounds.outWidth, bounds.outHeight);
        options.inSampleSize = 1;
        while (longest / options.inSampleSize > MAX_EDGE * 2) options.inSampleSize *= 2;
        Bitmap decoded;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("Image unavailable");
            decoded = BitmapFactory.decodeStream(in, null, options);
        }
        if (decoded == null) throw new IOException("Invalid image");
        Bitmap optimized = decoded;
        try {
            float ratio = Math.min(1f, MAX_EDGE / (float) Math.max(decoded.getWidth(), decoded.getHeight()));
            if (ratio < 1f) optimized = Bitmap.createScaledBitmap(decoded,
                    Math.max(1, Math.round(decoded.getWidth() * ratio)),
                    Math.max(1, Math.round(decoded.getHeight() * ratio)), true);
            AtomicFile file = new AtomicFile(path(context, game));
            FileOutputStream out = file.startWrite();
            try {
                if (!optimized.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("Cannot encode image");
                file.finishWrite(out);
            } catch (IOException | RuntimeException e) { file.failWrite(out); throw e; }
        } finally {
            if (optimized != decoded) optimized.recycle();
            decoded.recycle();
        }
    }

    static void remove(Context context, GameVariant game) { new AtomicFile(path(context, game)).delete(); }
}
