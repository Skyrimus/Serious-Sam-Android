package com.seriousandroid.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.ImageView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.seriousandroid.BuildConfig;
import com.seriousandroid.GamePaths;
import com.seriousandroid.ui.PortUi;
import com.seriousandroid.ui.PortNavigation;
import com.seriousandroid.GameVariant;
import com.seriousandroid.R;
import com.seriousandroid.input.ControllerMonitorActivity;
import java.util.EnumMap;
import java.util.concurrent.atomic.AtomicBoolean;

/** Biblioteca de juegos. Nunca carga los motores, que viven en procesos independientes. */
public final class LauncherActivity extends Activity {
    private static final int IMPORT_TFE = 401, IMPORT_TSE = 402, REPAIR_TFE = 403, REPAIR_TSE = 404, MAIN_TFE = 405, MAIN_TSE = 406, COVER_TFE = 407, COVER_TSE = 408;
    private static final AtomicBoolean IMPORTING = new AtomicBoolean(false);
    private final EnumMap<GameVariant, TextView> status = new EnumMap<>(GameVariant.class);
    private final EnumMap<GameVariant, Button> play = new EnumMap<>(GameVariant.class);
    private final java.util.List<Button> dataActions = new java.util.ArrayList<>();
    private final EnumMap<GameVariant, Button> imports = new EnumMap<>(GameVariant.class);

    private final PortNavigation navigation = new PortNavigation();
    private final EnumMap<GameVariant, ImageView> covers = new EnumMap<>(GameVariant.class);
    private final EnumMap<GameVariant, TextView> coverHints = new EnumMap<>(GameVariant.class);
    private final EnumMap<GameVariant, Bitmap> coverBitmaps = new EnumMap<>(GameVariant.class);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        render();
    }

    private void render() {
        status.clear(); play.clear(); imports.clear(); dataActions.clear(); covers.clear(); coverHints.clear();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = PortUi.column(this);
        content.setBackgroundColor(PortUi.BACKGROUND);
        int pad = PortUi.dp(this, 16);
        content.setPadding(pad, pad, pad, pad);
        scroll.addView(content);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.seriousandroid_logo);
        logo.setContentDescription(getString(R.string.app_name));
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        header.addView(logo, new LinearLayout.LayoutParams(PortUi.dp(this, 56), PortUi.dp(this, 56)));
        LinearLayout titles = PortUi.column(this);
        titles.setPadding(pad, 0, 0, 0);
        titles.addView(PortUi.text(this, getString(R.string.app_name), 24, PortUi.TEXT, true));
        titles.addView(PortUi.text(this, BuildConfig.VERSION_NAME + "  ·  " + getString(R.string.launcher_subtitle), 13, PortUi.MUTED, false));
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(header);
        PortUi.heading(content, R.string.ui_library);

        boolean wide = getResources().getConfiguration().screenWidthDp >= 640;
        LinearLayout games = new LinearLayout(this);
        games.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        content.addView(games);
        for (GameVariant game : GameVariant.values()) {
            try { GamePaths.ensure(this, game); }
            catch (java.io.IOException ignored) { /* El estado indicará que faltan datos. */ }
            LinearLayout card = createGameCard(game, wide);
            LinearLayout.LayoutParams lp = wide ? new LinearLayout.LayoutParams(0, -2, 1)
                    : new LinearLayout.LayoutParams(-1, -2);
            if (wide && game == GameVariant.TSE) lp.leftMargin = PortUi.dp(this, 12);
            if (!wide) lp.bottomMargin = PortUi.dp(this, 12);
            games.addView(card, lp);
        }
        PortUi.heading(content, R.string.ui_shared);
        LinearLayout tools = PortUi.column(this);
        if (wide) tools.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(tools);
        Button profiles = PortUi.button(this, getString(R.string.controller_profiles), false,
                () -> startActivity(new Intent(this, com.seriousandroid.input.ControllerProfileActivity.class)));
        Button monitor = PortUi.button(this, getString(R.string.input_monitor_title), false,
                () -> startActivity(new Intent(this, ControllerMonitorActivity.class)));
        for (Button tool : new Button[]{profiles, monitor}) {
            LinearLayout.LayoutParams lp = wide ? new LinearLayout.LayoutParams(0, -2, 1) : new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = PortUi.dp(this, 6);
            if (wide && tool == monitor) lp.leftMargin = PortUi.dp(this, 8);
            tools.addView(tool, lp);
        }
        PortUi.heading(content, R.string.project_about);
        PortUi.addButton(content, getString(R.string.project_github), false, () -> com.seriousandroid.ProjectLinks.open(this));
        setContentView(scroll);
        refresh();
    }

    private LinearLayout createGameCard(GameVariant game, boolean wide) {
        LinearLayout card = PortUi.column(this);
        card.setBackground(PortUi.surface(this, PortUi.SURFACE, 0));
        int pad = PortUi.dp(this, 12);
        card.setPadding(pad, pad, pad, pad);
        ImageView cover = new ImageView(this);
        cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
        cover.setContentDescription(game.title);
        cover.setBackground(PortUi.surface(this, PortUi.BACKGROUND, 0));
        card.addView(cover, new LinearLayout.LayoutParams(-1, PortUi.dp(this, wide ? 152 : 190)));
        covers.put(game, cover);
        TextView hint = PortUi.text(this, "", 12, PortUi.MUTED, false);
        hint.setGravity(Gravity.CENTER);
        card.addView(hint); coverHints.put(game, hint);
        showCover(game);
        TextView title = PortUi.text(this, game.title, 19, PortUi.TEXT, true);
        title.setPadding(0, pad, 0, 0);
        card.addView(title);
        card.addView(PortUi.text(this, getString(game == GameVariant.TFE ? R.string.ui_cover_tfe : R.string.ui_cover_tse), 12, PortUi.MUTED, false));
        TextView state = PortUi.text(this, "", 14, PortUi.MUTED, false);
        state.setPadding(0, PortUi.dp(this, 8), 0, PortUi.dp(this, 4));
        card.addView(state); status.put(game, state);
        play.put(game, PortUi.addButton(card, getString(R.string.launcher_play), true, () -> launch(game)));
        imports.put(game, PortUi.addButton(card, getString(R.string.launcher_import), false, () -> pickFolder(game, false)));
        dataActions.add(PortUi.addButton(card, getString(R.string.data_manage), false, () -> dataMenu(game)));
        dataActions.add(PortUi.addButton(card, getString(R.string.port_entry), false,
                () -> startActivity(new Intent(this, game.settingsActivity()))));
        return card;
    }

    private void showCover(GameVariant game) {
        ImageView cover = covers.get(game);
        if (cover == null) return;
        Bitmap bitmap = coverBitmaps.get(game);
        if (bitmap == null) {
            bitmap = GameCoverStore.read(this, game);
            if (bitmap != null) coverBitmaps.put(game, bitmap);
        }
        if (bitmap != null) cover.setImageBitmap(bitmap);
        else cover.setImageResource(R.drawable.seriousandroid_logo);
        TextView hint = coverHints.get(game);
        if (hint != null) {
            hint.setText(R.string.ui_cover_missing);
            hint.setVisibility(bitmap == null ? android.view.View.VISIBLE : android.view.View.GONE);
        }
    }

    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        navigation.reset();
        render();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        return navigation.key(event, super::dispatchKeyEvent);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        return navigation.motion(event, super::dispatchKeyEvent) || super.dispatchGenericMotionEvent(event);
    }

    @Override protected void onResume() {
        super.onResume();
        navigation.reset();
        refresh();
    }

    private void refresh() {
        boolean busy = IMPORTING.get();
        for (Button action : dataActions) action.setEnabled(!busy);
        for (GameVariant game : GameVariant.values()) {
            boolean ready = GamePaths.isReady(this, game);
            status.get(game).setTextColor(!busy && ready ? 0xff9bd3a4 : PortUi.MUTED);
            status.get(game).setText(busy ? getString(R.string.launcher_importing)
                    : ready ? getString(R.string.launcher_ready)
                    : getString(R.string.launcher_missing, game.archiveNames()));
            play.get(game).setEnabled(ready && !busy);
            imports.get(game).setEnabled(!busy);
            imports.get(game).setVisibility(ready ? android.view.View.GONE : android.view.View.VISIBLE);
        }
    }

    private void dataMenu(GameVariant game) {
        if (IMPORTING.get()) return;
        String[] choices = {getString(R.string.launcher_import), getString(R.string.data_verify),
            getString(R.string.data_repair), getString(R.string.data_replace_main, game.archiveNames()),
            getString(R.string.ui_cover_import), getString(R.string.ui_cover_remove)};
        new AlertDialog.Builder(this).setTitle(game.title + " — " + getString(R.string.data_manage))
            .setItems(choices, (d,w) -> {
                switch(w) {
                    case 0: pickFolder(game,false); break;
                    case 1: verify(game); break;
                    case 2: new AlertDialog.Builder(this).setMessage(R.string.data_repair_warning)
                        .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(x,y)->pickFolder(game,true)).show(); break;
                    case 3: new AlertDialog.Builder(this).setMessage(getString(R.string.data_replace_main_warning,game.archiveNames()))
                        .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(x,y)->pickMainArchive(game)).show(); break;
                    case 4: pickCover(game); break;
                    case 5: GameCoverStore.remove(this, game); coverBitmaps.remove(game); showCover(game); break;
                }
            }).setNegativeButton(android.R.string.cancel,null).show();
    }

    private void verify(GameVariant game) {
        if (!IMPORTING.compareAndSet(false, true)) return;
        refresh();
        new Thread(() -> {
            String result;
            try { result = ArchiveAudit.report(getApplicationContext(), game); }
            catch (Exception e) { result = e.toString(); }
            finally { IMPORTING.set(false); }
            final String report = result;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                refresh();
                new AlertDialog.Builder(this).setTitle(R.string.data_verify).setMessage(report)
                        .setPositiveButton(android.R.string.ok, null)
                        .setNeutralButton(R.string.data_copy_report, (d,w) -> {
                            android.content.ClipboardManager clipboard = (android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("GRO audit", report));
                        }).show();
            });
        }, "archive-audit").start();
    }

    private void launch(GameVariant game) {
        if (IMPORTING.get() || !GamePaths.isReady(this, game)) return;
        startActivity(new Intent(this, game.gameActivity()));
    }

    private void pickFolder(GameVariant game, boolean repair) {
        if (IMPORTING.get()) return;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivityForResult(intent, repair ? (game == GameVariant.TFE ? REPAIR_TFE : REPAIR_TSE) : (game == GameVariant.TFE ? IMPORT_TFE : IMPORT_TSE));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, R.string.launcher_no_picker, Toast.LENGTH_LONG).show();
        }
    }

    private void pickMainArchive(GameVariant game) {
        if (IMPORTING.get()) return;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivityForResult(intent, game == GameVariant.TFE ? MAIN_TFE : MAIN_TSE); }
        catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, R.string.launcher_no_picker, Toast.LENGTH_LONG).show();
        }
    }

    private void pickCover(GameVariant game) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivityForResult(intent, game == GameVariant.TFE ? COVER_TFE : COVER_TSE); }
        catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, R.string.launcher_no_picker, Toast.LENGTH_LONG).show();
        }
    }

    private void importCover(GameVariant game, Uri uri) {
        if (!IMPORTING.compareAndSet(false, true)) return;
        refresh();
        new Thread(() -> {
            String message;
            try {
                GameCoverStore.importCover(getApplicationContext(), game, uri);
                message = getString(R.string.ui_cover_added);
            } catch (Exception e) { message = getString(R.string.ui_cover_error, e.getMessage()); }
            finally { IMPORTING.set(false); }
            final String text = message;
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) return;
                coverBitmaps.remove(game);
                showCover(game);
                refresh();
                Toast.makeText(this, text, Toast.LENGTH_LONG).show();
            });
        }, "cover-import").start();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result == RESULT_OK && data != null && data.getData() != null
                && (request == COVER_TFE || request == COVER_TSE)) {
            importCover(request == COVER_TFE ? GameVariant.TFE : GameVariant.TSE, data.getData());
            return;
        }
        if (result != RESULT_OK || data == null || data.getData() == null
                || (request != IMPORT_TFE && request != IMPORT_TSE && request != REPAIR_TFE && request != REPAIR_TSE && request != MAIN_TFE && request != MAIN_TSE)) return;
        if (!IMPORTING.compareAndSet(false, true)) return;
        final GameVariant game = (request == IMPORT_TFE || request == REPAIR_TFE || request == MAIN_TFE) ? GameVariant.TFE : GameVariant.TSE;
        final Uri folder = data.getData();
        refresh();
        new Thread(() -> {
            String message;
            try {
                int count = (request == MAIN_TFE || request == MAIN_TSE)
                        ? GameImporter.repairMainArchive(getApplicationContext(), game, folder)
                        : GameImporter.importFolder(getApplicationContext(), game, folder, request == REPAIR_TFE || request == REPAIR_TSE);
                message = getString(R.string.data_import_done, count);
            } catch (Exception e) {
                message = getString(R.string.launcher_import_failed, e.getMessage());
            } finally {
                IMPORTING.set(false);
            }
            final String text = message;
            runOnUiThread(() -> {
                if (isDestroyed() || isFinishing()) return;
                refresh();
                new AlertDialog.Builder(this).setMessage(text).setPositiveButton(android.R.string.ok, null).show();
            });
        }, "game-data-import").start();
    }
}
