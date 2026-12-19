package com.matrix.codzombies;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Debug;
import android.os.PowerManager;
import android.provider.DocumentsContract;
import android.view.Gravity;
import android.view.WindowManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipFile;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.io.File;
import java.io.InputStream;
import java.io.FileOutputStream;

/**
 * MATRIX game-library shell. Imports and identifies a PC game package; it does not
 * execute Windows binaries or claim that an Android Unreal runtime is connected.
 */
public final class MainActivity extends Activity implements SensorEventListener {
    private static final int PICK_FOLDER = 41, PICK_ZIP = 42;
    private SensorManager sensorManager;
    private Sensor gyro;
    private TextView stats, gyroText, libraryText, deviceText;
    private String profile = "4 GB";
    private int renderScale = 70;
    private long previousFrame;
    private final long[] samples = new long[60];
    private int cursor, count;
    private float gx, gy, gz;

    private final Runnable updateStats = new Runnable() {
        @Override public void run() {
            long now = System.nanoTime();
            if (previousFrame != 0) {
                samples[cursor] = now - previousFrame;
                cursor = (cursor + 1) % samples.length;
                if (count < samples.length) count++;
            }
            previousFrame = now;
            long sum = 0;
            for (int i = 0; i < count; i++) sum += samples[i];
            double fps = sum == 0 ? 0 : count * 1_000_000_000.0 / sum;
            int pssMb = (int) (Debug.getPss() / 1024L);
            int thermal = -1;
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                PowerManager pm = getSystemService(PowerManager.class);
                if (pm != null) thermal = pm.getCurrentThermalStatus();
            }
            stats.setText(String.format(Locale.US,
                "UI FPS  %.0f\nSAMPLES  %d\nPROCESS PSS  %d MB\nPROFILE  %s\nQUALITY TARGET  %d%%\nTHERMAL  %d\n\nGAME RUNTIME  NOT CONNECTED",
                fps, count, pssMb, profile, renderScale, thermal));
            gyroText.setText(gyro == null ? "GYROSCOPE  NOT AVAILABLE" :
                String.format(Locale.US, "GYRO  %.2f  %.2f  %.2f", gx, gy, gz));
            stats.postDelayed(this, 500);
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(5894 | 1024 | 512 | 4096);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        gyro = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xff08090d);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(14), dp(12), dp(14), dp(16));
        scroll.addView(content);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout hero = card();
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(14), dp(12), dp(14), dp(12));
        ZombieArtView zombie = new ZombieArtView(this);
        hero.addView(zombie, new LinearLayout.LayoutParams(dp(112), dp(112)));
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        TextView heading = text("MATRIX", 28, 0xffff333f, true);
        brand.addView(heading);
        TextView sub = text("COD ZOMBIES  /  ANDROID", 15, 0xffffffff, true);
        brand.addView(sub);
        TextView tagline = text("PLAY  •  SURVIVE  •  ENJOY", 11, 0xffffbd35, true);
        brand.addView(tagline);
        hero.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        content.addView(hero, sectionParams());

        TextView deviceTitle = text("DEVICE PREFLIGHT", 14, 0xffff4a4a, true);
        content.addView(deviceTitle, topMargin());
        deviceText = text("CHECKING GPU / ABI / VULKAN...", 11, 0xffd2d2d2, false);
        LinearLayout deviceCard = card();
        deviceCard.addView(deviceText);
        content.addView(deviceCard, sectionParams());

        TextView importTitle = text("GAME LIBRARY  /  IMPORT", 14, 0xffff4a4a, true);
        content.addView(importTitle, topMargin());
        LinearLayout imports = card();
        imports.setOrientation(LinearLayout.HORIZONTAL);
        Button folder = actionButton("IMPORT GAME FOLDER");
        folder.setOnClickListener(v -> pickFolder());
        imports.addView(folder, new LinearLayout.LayoutParams(0, dp(52), 1));
        Button zip = actionButton("IMPORT ZIP");
        zip.setOnClickListener(v -> pickZip());
        LinearLayout.LayoutParams zipParams = new LinearLayout.LayoutParams(0, dp(52), 1);
        zipParams.leftMargin = dp(8);
        imports.addView(zip, zipParams);
        content.addView(imports, sectionParams());

        libraryText = text("NO GAME SOURCE SELECTED", 12, 0xffeeeeee, false);
        LinearLayout libraryCard = card();
        libraryCard.addView(libraryText);
        content.addView(libraryCard, sectionParams());

        TextView performanceTitle = text("PERFORMANCE CONTROL", 14, 0xffff4a4a, true);
        content.addView(performanceTitle, topMargin());
        LinearLayout performanceCard = card();
        performanceCard.setOrientation(LinearLayout.VERTICAL);
        AdaptiveSettings.attach(this, performanceCard);
        content.addView(performanceCard, sectionParams());

        TextView monitorTitle = text("LIVE DEVICE MONITOR", 14, 0xffff4a4a, true);
        content.addView(monitorTitle, topMargin());
        LinearLayout monitor = card();
        monitor.setOrientation(LinearLayout.VERTICAL);
        stats = text("INITIALIZING MONITOR...", 12, 0xffeeeeee, false);
        monitor.addView(stats);
        gyroText = text("GYROSCOPE: WAITING", 11, 0xffbbbbbb, false);
        monitor.addView(gyroText);
        content.addView(monitor, sectionParams());

        TextView runtime = text("WINDOWS RUNTIME: NOT CONNECTED", 13, 0xffffc04d, true);
        LinearLayout runtimeCard = card();
        runtimeCard.addView(runtime);
        TextView runtimeNote = text("Files can be scanned, but the Windows game is not launched yet. Runtime compatibility testing is the next gate.", 11, 0xffcccccc, false);
        runtimeCard.addView(runtimeNote);
        content.addView(runtimeCard, sectionParams());

        TextView gateTitle = text("RUNTIME COMPATIBILITY GATE", 14, 0xffff4a4a, true);
        content.addView(gateTitle, topMargin());
        LinearLayout gateCard = card();
        TextView gateText = text("CHECKING ANDROID RUNTIME PREREQUISITES...", 11, 0xffdddddd, false);
        gateCard.addView(gateText);
        content.addView(gateCard, sectionParams());

        setContentView(root);
        new Thread(() -> {
            final String result = DeviceProbe.inspect(this);
            runOnUiThread(() -> deviceText.setText(result));
        }, "matrix-device-probe").start();
        new Thread(() -> {\n            final String gate = RuntimePreflight.inspect(this);\n            runOnUiThread(() -> gateText.setText(gate));\n        }, "matrix-runtime-preflight").start();\n        updateStats.run();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xff14161d);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), 0xff65232b);
        box.setBackground(bg);
        return box;
    }

    private LinearLayout.LayoutParams sectionParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(7);
        return p;
    }

    private LinearLayout.LayoutParams topMargin() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        return p;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD);
        return t;
    }

    private Button actionButton(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextSize(11);
        b.setTextColor(0xffffffff);
        b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff9f1825));
        return b;
    }

    private void pickFolder() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, PICK_FOLDER);
    }

    private void pickZip() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/zip");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivityForResult(i, PICK_ZIP);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == PICK_FOLDER) {
            final int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            try { getContentResolver().takePersistableUriPermission(uri, flags); } catch (Exception ignored) { }
            inspectFolder(uri);
        } else if (requestCode == PICK_ZIP) {
            inspectZip(uri);
        }
    }

    private void inspectFolder(Uri tree) {
        new Thread(() -> {
            int exe = 0, utoc = 0, ucas = 0, pak = 0, visited = 0;
            ArrayDeque<Uri> pending = new ArrayDeque<>();
            Set<String> seen = new HashSet<>();
            pending.add(DocumentsContract.buildDocumentUriUsingTree(tree,
                DocumentsContract.getTreeDocumentId(tree)));
            while (!pending.isEmpty() && visited < 20000) {
                Uri parent = pending.removeFirst();
                String id = DocumentsContract.getDocumentId(parent);
                if (!seen.add(id)) continue;
                Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, id);
                try (Cursor c = getContentResolver().query(children,
                    new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null)) {
                    if (c == null) continue;
                    while (c.moveToNext() && visited < 20000) {
                        visited++;
                        String childId = c.getString(0);
                        String name = c.getString(1);
                        String mime = c.getString(2);
                        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
                        if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                            pending.add(DocumentsContract.buildDocumentUriUsingTree(tree, childId));
                        } else if (lower.endsWith(".exe")) exe++;
                        else if (lower.endsWith(".utoc")) utoc++;
                        else if (lower.endsWith(".ucas")) ucas++;
                        else if (lower.endsWith(".pak")) pak++;
                    }
                } catch (Exception ignored) { }
            }
            final String report = buildReport("FOLDER", exe, utoc, ucas, pak, visited);
            runOnUiThread(() -> libraryText.setText(report));
        }).start();
    }

    private void inspectZip(Uri uri) {
        new Thread(() -> {
            File temp = new File(getCacheDir(), "selected-game.zip");
            int exe = 0, utoc = 0, ucas = 0, pak = 0, entries = 0;
            String error = null;
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(temp)) {
                if (in == null) throw new IllegalStateException("Cannot open selected ZIP");
                byte[] buffer = new byte[1024 * 1024];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            } catch (Exception e) { error = e.getMessage(); }
            if (error == null) {
                try (ZipFile z = new ZipFile(temp)) {
                    Enumeration<? extends ZipEntry> all = z.entries();
                    while (all.hasMoreElements() && entries < 200000) {
                        ZipEntry e = all.nextElement();
                        if (e.isDirectory()) continue;
                        entries++;
                        String name = e.getName().toLowerCase(Locale.ROOT);
                        if (name.endsWith(".exe")) exe++;
                        else if (name.endsWith(".utoc")) utoc++;
                        else if (name.endsWith(".ucas")) ucas++;
                        else if (name.endsWith(".pak")) pak++;
                    }
                } catch (Exception e) { error = "ZIP unreadable: " + e.getMessage(); }
            }
            final String report = error == null ? buildReport("ZIP", exe, utoc, ucas, pak, entries) : "ZIP ERROR: " + error;
            runOnUiThread(() -> libraryText.setText(report));
            // The temporary ZIP is only inspected, not extracted or executed.
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
        }).start();
    }

    private String buildReport(String source, int exe, int utoc, int ucas, int pak, int total) {
        boolean unreal = utoc > 0 && ucas > 0;
        return source + " SCAN COMPLETE\nFILES CHECKED: " + total +
            "\nEXE: " + exe + "   UTOC: " + utoc + "   UCAS: " + ucas + "   PAK: " + pak +
            (unreal ? "\nUNREAL IOSTORE CONTENT DETECTED" : "\nUNREAL IOSTORE PAIR NOT FOUND") +
            "\nSTATUS: FILES IDENTIFIED ONLY — WINDOWS GAME RUNTIME NOT CONNECTED";
    }

    private void addPreset(LinearLayout row, String name, int scale) {
        Button b = new Button(this);
        b.setText(name);
        b.setTextSize(10);
        b.setOnClickListener(v -> { profile = name; renderScale = scale; });
        row.addView(b, new LinearLayout.LayoutParams(0, 52, 1));
    }

    @Override protected void onResume() {
        super.onResume();
        if (gyro != null) sensorManager.registerListener(this, gyro, SensorManager.SENSOR_DELAY_GAME);
    }
    @Override protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
        if (stats != null) stats.removeCallbacks(updateStats);
    }
    @Override public void onSensorChanged(SensorEvent e) { gx=e.values[0]; gy=e.values[1]; gz=e.values[2]; }
    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }
}
