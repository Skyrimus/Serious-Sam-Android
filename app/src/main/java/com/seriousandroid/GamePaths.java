package com.seriousandroid;

import android.content.Context;
import java.io.File;
import java.io.IOException;

/** Los archivos originales y los datos modificables de cada juego se mantienen separados. */
public final class GamePaths {
    private GamePaths() {}
    // El bloqueo privado es compartido por el lanzador y el proceso del juego.
    private static DataLock runtimeLock;
    public static final class DataLock implements java.io.Closeable {
        private final java.io.RandomAccessFile file;
        private final java.nio.channels.FileLock lock;
        private DataLock(java.io.RandomAccessFile file, java.nio.channels.FileLock lock) {this.file=file;this.lock=lock;}
        @Override public void close() throws IOException { try { lock.release(); } finally { file.close(); } }
    }
    public static DataLock acquire(Context context,GameVariant game) throws IOException {
        java.io.RandomAccessFile file = new java.io.RandomAccessFile(new File(context.getFilesDir(),game.id+".data.lock"),"rw");
        try {
            java.nio.channels.FileLock lock = file.getChannel().tryLock();
            if(lock==null) throw new IOException("Game data is in use — close the game before importing or repairing.");
            return new DataLock(file,lock);
        } catch(java.nio.channels.OverlappingFileLockException e) {
            file.close(); throw new IOException("Game data is in use",e);
        } catch(IOException|RuntimeException e) {file.close();throw e;}
    }
    public static synchronized void lockRuntime(Context context,GameVariant game) throws IOException {
        if(runtimeLock==null)runtimeLock=acquire(context,game);
    }
    public static synchronized void unlockUnstartedRuntime() {
        if(runtimeLock!=null){try{runtimeLock.close();}catch(IOException ignored){}runtimeLock=null;}
    }

    public static File data(Context context, GameVariant game) {
        File base = context.getObbDir();
        if (base == null) throw new IllegalStateException("OBB storage unavailable");
        return new File(base, game.id);
    }

    public static File home(Context context, GameVariant game) {
        File base = context.getExternalFilesDir(null);
        if (base == null) throw new IllegalStateException("App storage unavailable");
        return new File(base, game.id);
    }

    public static void ensure(Context context, GameVariant game) throws IOException {
        try {
            mkdir(data(context, game));
            mkdir(home(context, game));
        } catch (IllegalStateException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    public static void mkdir(File dir) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("Cannot create " + dir);
        }
    }

    public static boolean isReady(Context context, GameVariant game) {
        try {
            File[] files = data(context, game).listFiles();
            if (files == null) return false;
            for (File archive : files) {
                if (game.acceptsMainArchive(archive.getName()) && archive.isFile() && archive.length() > 0) return true;
            }
            return false;
        } catch (IllegalStateException e) {
            return false;
        }
    }
}
