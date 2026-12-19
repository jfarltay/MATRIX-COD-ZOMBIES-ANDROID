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
        root.setBackgroundColor(0xff080a0e);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(18, 16, 18, 8);
        TextView heading = new TextView(this);
        heading.setText("MATRIX  /  COD ZOMBIES");
        heading.setTextColor(0xffff3333);
        heading.setTextSize(23);
        content.addView(heading);

        TextView hint = new TextView(this);
        hint.setText("IMPORT YOUR PC GAME FILES");
        hint.setTextColor(0xffbbbbbb);
        hint.setTextSize(12);
        content.addView(hint);

        deviceText = new TextView(this);
        deviceText.setTextColor(0xffbbbbbb);
        deviceText.setTextSize(11);
        deviceText.setText("DEVICE PREFLIGHT: CHECKING GPU / ABI...");
        content.addView(deviceText);

        LinearLayout imports = new LinearLayout(this);
        Button folder = new Button(this);
        folder.setText("SELECT GAME FOLDER");
        folder.setOnClickListener(v -> pickFolder());
        imports.addView(folder, new LinearLayout.LayoutParams(0, 56, 1));
        Button zip = new Button(this);
        zip.setText("SELECT ZIP");
        zip.setOnClickListener(v -> pickZip());
        imports.addView(zip, new LinearLayout.LayoutParams(0, 56, 1));
        content.addView(imports);

        libraryText = new TextView(this);
        libraryText.setTextColor(0xffeeeeee);
        libraryText.setTextSize(12);
        libraryText.setText("GAME LIBRARY: NO SOURCE SELECTED");
        content.addView(libraryText);

        stats = new TextView(this);
        stats.setTextColor(0xffeeeeee);
        stats.setTextSize(13);
        content.addView(stats);

        gyroText = new TextView(this);
        gyroText.setTextColor(0xffbbbbbb);
        gyroText.setTextSize(12);
        content.addView(gyroText);

        LinearLayout presets = new LinearLayout(this);
        presets.setGravity(Gravity.CENTER);
        addPreset(presets, "4 GB", 70);
        addPreset(presets, "6 GB", 85);
        addPreset(presets, "8 GB", 100);
        content.addView(presets);
        AdaptiveSettings.attach(this, content);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        new Thread(() -> {
            final String result = DeviceProbe.inspect(this);
            runOnUiThread(() -> deviceText.setText(result));
        }, "matrix-device-probe").start();
        updateStats.run();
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
