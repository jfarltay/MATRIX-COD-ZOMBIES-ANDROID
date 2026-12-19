package com.matrix.codzombies;

import android.app.Activity;
import android.os.Bundle;
import android.os.Debug;
import android.os.PowerManager;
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

/** Android input/performance shell. It deliberately does not pretend the game runtime is connected. */
public final class MainActivity extends Activity implements SensorEventListener {
    private SensorManager sensorManager;
    private Sensor gyro;
    private TextView stats, gyroText;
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
            int pssMb = Debug.getPss() / 1024;
            int thermal = -1;
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                PowerManager pm = getSystemService(PowerManager.class);
                if (pm != null) thermal = pm.getCurrentThermalStatus();
            }
            stats.setText(String.format(Locale.US,
                "FPS  %.0f\nFRAME SAMPLES  %d\nPROCESS PSS  %d MB\nPROFILE  %s\nRENDER SCALE TARGET  %d%%\nTHERMAL STATUS  %d\n\nGAME RUNTIME  NOT CONNECTED",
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
        TextView heading = new TextView(this);
        heading.setText("MATRIX  /  COD ZOMBIES");
        heading.setTextColor(0xffff3333);
        heading.setTextSize(23);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        hp.topMargin = 18;
        root.addView(heading, hp);

        stats = new TextView(this);
        stats.setTextColor(0xffeeeeee);
        stats.setTextSize(14);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT);
        sp.setMargins(20, 65, 0, 0);
        root.addView(stats, sp);

        gyroText = new TextView(this);
        gyroText.setTextColor(0xffbbbbbb);
        gyroText.setTextSize(12);
        FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        gp.bottomMargin = 14;
        root.addView(gyroText, gp);

        LinearLayout hud = new LinearLayout(this);
        hud.setGravity(Gravity.CENTER);
        String[] labels = {"MOVE", "LOOK", "FIRE", "AIM", "RELOAD", "JUMP"};
        for (String label : labels) {
            Button button = new Button(this);
            button.setText(label);
            button.setTextSize(9);
            hud.addView(button, new LinearLayout.LayoutParams(0, 112, 1));
        }
        FrameLayout.LayoutParams hdp = new FrameLayout.LayoutParams(-1, 120, Gravity.BOTTOM);
        hdp.setMargins(8, 0, 8, 48);
        root.addView(hud, hdp);

        LinearLayout presets = new LinearLayout(this);
        presets.setGravity(Gravity.CENTER);
        addPreset(presets, "4 GB", 70);
        addPreset(presets, "6 GB", 85);
        addPreset(presets, "8 GB", 100);
        root.addView(presets, new FrameLayout.LayoutParams(-1, 54, Gravity.BOTTOM));
        setContentView(root);
        updateStats.run();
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
        stats.removeCallbacks(updateStats);
    }

    @Override public void onSensorChanged(SensorEvent e) {
        gx = e.values[0]; gy = e.values[1]; gz = e.values[2];
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }
}
