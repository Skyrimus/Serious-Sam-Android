package com.seriousandroid;

import android.app.Activity;

/** Identificadores estables compartidos por el lanzador, las rutas, preferencias y JNI. */
public enum GameVariant {
    TFE("sstfe", "SeriousSamTFE", "1_00c.gro", "The First Encounter"),
    TSE("sstse", "SeriousSamTSE", "SE1_00.gro", "The Second Encounter");

    public final String id;
    public final String libraryName;
    public final String mainArchive;
    public final String title;

    GameVariant(String id, String libraryName, String mainArchive, String title) {
        this.id = id;
        this.libraryName = libraryName;
        this.mainArchive = mainArchive;
        this.title = title;
    }

    public boolean acceptsMainArchive(String name) {
        return name != null && (mainArchive.equalsIgnoreCase(name)
                || (this == TFE && "1_00_a.gro".equalsIgnoreCase(name)));
    }
    public String archiveNames() {
        return this == TFE ? "1_00_a.gro / 1_00c.gro" : mainArchive;
    }
    public String canonicalArchiveName(String name) {
        if (this == TFE && "1_00_a.gro".equalsIgnoreCase(name)) return "1_00_a.gro";
        return mainArchive;
    }

    public String preferencesName() { return "game_" + id; }

    public Class<? extends Activity> gameActivity() {
        return this == TFE ? MainActivity.Tfe.class : MainActivity.Tse.class;
    }

    public Class<? extends Activity> settingsActivity() {
        return this == TFE ? SettingsActivity.Tfe.class : SettingsActivity.Tse.class;
    }
}
