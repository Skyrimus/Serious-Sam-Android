package com.seriousandroid.launcher;

import android.content.Context;
import android.net.Uri;
import androidx.documentfile.provider.DocumentFile;
import com.seriousandroid.GamePaths;
import com.seriousandroid.GameVariant;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** Importa una carpeta del usuario mediante SAF; no descarga ni extrae archivos GRO. */
final class GameImporter {
    private GameImporter() {}

    static int importFolder(Context context, GameVariant game, Uri uri, boolean repair) throws IOException {
        try (GamePaths.DataLock lock = GamePaths.acquire(context,game)) {
            return importLocked(context,game,uri,repair);
        }
    }
    static int repairMainArchive(Context context, GameVariant game, Uri uri) throws IOException {
        try (GamePaths.DataLock lock = GamePaths.acquire(context, game)) {
            GamePaths.ensure(context, game);
            DocumentFile source = DocumentFile.fromSingleUri(context, uri);
            if (source == null || !source.isFile() || !game.acceptsMainArchive(source.getName())) {
                throw new IOException("Select " + game.archiveNames());
            }
            return copyFile(context, source, GamePaths.data(context, game), true, true, game);
        }
    }

    private static int importLocked(Context context, GameVariant game, Uri uri, boolean repair) throws IOException {
        GamePaths.ensure(context, game);
        DocumentFile root = DocumentFile.fromTreeUri(context, uri);
        if (root == null || !root.isDirectory()) throw new IOException("Invalid game folder");
        DocumentFile[] entries = root.listFiles();
        boolean hasMain = GamePaths.isReady(context, game);
        for (DocumentFile entry : entries) {
            if (entry.isFile() && game.acceptsMainArchive(entry.getName())) hasMain = true;
        }
        if (!hasMain) throw new IOException("Missing " + game.archiveNames());
        // Evita importar por error la carpeta del otro juego.
        GameVariant other = game == GameVariant.TFE ? GameVariant.TSE : GameVariant.TFE;
        for (DocumentFile entry : entries) {
            if (entry.isFile() && other.acceptsMainArchive(entry.getName())) {
                throw new IOException("Select a folder containing only " + game.title);
            }
        }
        int count = 0;
        for (DocumentFile entry : entries) {
            String name = entry.getName();
            if (entry.isFile() && name != null && name.toLowerCase(Locale.ROOT).endsWith(".gro")) {
                count += copyFile(context, entry, GamePaths.data(context, game), true, repair, game);
            } else if (entry.isDirectory() && name != null) {
                // Admite recursos originales sin empaquetar, sin importar partidas ni ajustes.
                for (String folder : new String[]{"Levels","Data","Textures","Models","Sounds","Music","Animations","Classes","Demos","Fonts"}) {
                    if (folder.equalsIgnoreCase(name)) {
                        count += copyTree(context, entry, new File(GamePaths.home(context, game), folder), 0);
                        break;
                    }
                }
            }
        }
        if (!GamePaths.isReady(context, game)) throw new IOException("Missing " + game.archiveNames());
        return count;
    }

    private static String safeName(DocumentFile source) throws IOException {
        String name = source.getName();
        if (name == null || name.isEmpty() || name.equals(".") || name.equals("..")
                || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0 || name.indexOf('\0') >= 0) {
            throw new IOException("Invalid document name");
        }
        return name;
    }

    private static int copyTree(Context context, DocumentFile source, File target, int depth) throws IOException {
        if (depth > 32) throw new IOException("Level folder nesting exceeds limit");
        GamePaths.mkdir(target);
        int count = 0;
        for (DocumentFile child : source.listFiles()) {
            if (child.isDirectory()) count += copyTree(context, child, new File(target, safeName(child)), depth + 1);
            else if (child.isFile()) count += copyFile(context, child, target, false, false, null);
        }
        return count;
    }

    private static int copyFile(Context context, DocumentFile source, File target, boolean archive, boolean repair, GameVariant game) throws IOException {
        GamePaths.mkdir(target);
        String name = safeName(source);
        if (archive) {
            // Normaliza el nombre principal y la extensión para el motor sensible a mayúsculas.
            name = game.acceptsMainArchive(name) ? game.canonicalArchiveName(name)
                    : name.substring(0, name.length() - 4) + ".gro";
        }
        File dest = new File(target, name);
        if (archive && !dest.exists()) {
            File[] siblings = target.listFiles();
            if (siblings != null) for (File sibling : siblings) {
                if (sibling.getName().equalsIgnoreCase(name)) { dest = sibling; break; }
            }
        }
        if (dest.exists() && !dest.isFile()) throw new IOException("Invalid destination: " + name);
        if (dest.exists() && !repair) {
            if (archive && dest.length() == 0) throw new IOException("Invalid existing file: " + name + " — use repair");
            return 0;
        }
        File temp = File.createTempFile("import-", ".part", target);
        try {
            try (InputStream in = context.getContentResolver().openInputStream(source.getUri());
                 FileOutputStream out = new FileOutputStream(temp)) {
                if (in == null) throw new IOException("Cannot read " + name);
                byte[] buffer = new byte[256 * 1024];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                out.getFD().sync();
            }
            long expected = source.length();
            if ((archive && temp.length() == 0) || (expected > 0 && expected != temp.length())) {
                throw new IOException("Incomplete file: " + name);
            }
            if (archive) {
                try { ArchiveAudit.verify(temp); }
                catch (IOException e) { throw new IOException(name + ": " + e.getMessage(), e); }
            }
            if (dest.exists() && !repair) throw new IOException("Destination changed: " + name);
            // Reemplazo atómico en el mismo sistema de archivos tras validar el CRC.
            try { android.system.Os.rename(temp.getAbsolutePath(), dest.getAbsolutePath()); }
            catch (android.system.ErrnoException e) { throw new IOException("Cannot install " + name, e); }
            return 1;
        } finally {
            if (temp.exists()) temp.delete();
        }
    }
}
