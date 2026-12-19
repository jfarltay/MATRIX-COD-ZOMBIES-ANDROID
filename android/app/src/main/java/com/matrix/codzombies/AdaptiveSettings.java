package com.matrix.codzombies;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.Display;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Persistent adaptive graphics preferences. These values are a configuration
 * contract for a future game runtime; they do not change rendering until that
 * runtime is connected.
 */
public final class AdaptiveSettings {
    private static final String PREFS = "matrix_graphics";
    private AdaptiveSettings() {}

    public static void attach(Activity activity, LinearLayout parent) {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        TextView title = new TextView(activity);
        title.setText("\nADAPTIVE PERFORMANCE SETTINGS");
        title.setTextColor(0xffff4444);
        title.setTextSize(15);
        parent.addView(title);

        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        ActivityManager am = (ActivityManager) activity.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) am.getMemoryInfo(memory);
        long ramGb = Math.max(1, memory.totalMem / (1024L * 1024L * 1024L));
        String tier = ramGb <= 5 ? "LOW-END" : ramGb <= 8 ? "MID-RANGE" : "HIGH-END";
        TextView deviceTier = new TextView(activity);
        deviceTier.setText(String.format(Locale.US,
            "DEVICE CLASS: %s  |  SYSTEM RAM: %d GB", tier, ramGb));
        deviceTier.setTextColor(0xffbbbbbb);
        deviceTier.setTextSize(12);
        parent.addView(deviceTier);

        TextView fpsLabel = label(activity, parent, "TARGET FPS");
        List<Integer> fpsValues = new ArrayList<>();
        Display display = activity.getWindowManager().getDefaultDisplay();
        float refresh = display.getRefreshRate();
        int maxDisplayFps = Math.max(30, Math.round(refresh));
        int[] candidates = {20, 24, 30, 40, 45, 60, 90, 120};
        List<String> fpsNames = new ArrayList<>();
        for (int value : candidates) {
            if (value <= maxDisplayFps) {
                fpsValues.add(value);
                fpsNames.add(value + " FPS");
            }
        }
        if (fpsValues.isEmpty()) { fpsValues.add(30); fpsNames.add("30 FPS"); }
        Spinner fps = spinner(activity, parent, fpsNames);
        int savedFps = prefs.getInt("fps", tier.equals("LOW-END") ? 30 : 60);
        fps.setSelection(nearestIndex(fpsValues, savedFps));
        fps.setOnItemSelectedListener(new SimpleSelectionListener(position ->
            prefs.edit().putInt("fps", fpsValues.get(position)).apply()));

        TextView resolutionLabel = label(activity, parent, "RENDER SCALE");
        SeekBar resolution = new SeekBar(activity);
        resolution.setMax(75);
        resolution.setProgress(Math.max(0, Math.min(75, prefs.getInt("scale", tier.equals("LOW-END") ? 50 : 70) - 25)));
        parent.addView(resolution, new LinearLayout.LayoutParams(-1, 44));
        TextView resolutionValue = label(activity, parent, "70% — CONFIGURATION ONLY");
        resolutionValue.setText("RENDER SCALE: " + (resolution.getProgress() + 25) + "%");
        resolution.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int scale = progress + 25;
                resolutionValue.setText("RENDER SCALE: " + scale + "%");
                if (fromUser) prefs.edit().putInt("scale", scale).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        label(activity, parent, "GRAPHICS QUALITY");
        String[] qualityNames = {"Very Low", "Low", "Medium", "High", "Ultra"};
        Spinner quality = spinner(activity, parent, java.util.Arrays.asList(qualityNames));
        int defaultQuality = tier.equals("LOW-END") ? 0 : tier.equals("MID-RANGE") ? 1 : 2;
        quality.setSelection(Math.max(0, Math.min(4, prefs.getInt("quality", defaultQuality))));
        quality.setOnItemSelectedListener(new SimpleSelectionListener(position ->
            prefs.edit().putInt("quality", position).apply()));

        label(activity, parent, "ADVANCED OPTIONS");
        String[] toggles = {"Shadows", "Effects", "Post-processing", "View distance", "Texture quality"};
        for (String option : toggles) {
            final String key = option.toLowerCase(Locale.ROOT).replace(' ', '_');
            android.widget.CheckBox check = new android.widget.CheckBox(activity);
            check.setText(option);
            check.setTextColor(0xffdddddd);
            check.setTextSize(12);
            check.setButtonTintList(android.content.res.ColorStateList.valueOf(0xffff4444));
            check.setChecked(prefs.getBoolean(key, !tier.equals("LOW-END")));
            check.setOnCheckedChangeListener((button, checked) ->
                prefs.edit().putBoolean(key, checked).apply());
            parent.addView(check);
        }

        TextView note = new TextView(activity);
        note.setText("SAVED LOCALLY • GAME RUNTIME NOT CONNECTED • SETTINGS WILL APPLY AFTER RUNTIME INTEGRATION");
        note.setTextColor(0xffffbb66);
        note.setTextSize(11);
        parent.addView(note);
    }

    private static TextView label(Activity a, LinearLayout parent, String text) {
        TextView view = new TextView(a);
        view.setText(text);
        view.setTextColor(0xffdddddd);
        view.setTextSize(12);
        parent.addView(view);
        return view;
    }

    private static Spinner spinner(Activity a, LinearLayout parent, List<String> values) {
        Spinner spinner = new Spinner(a);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(a, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        parent.addView(spinner, new LinearLayout.LayoutParams(-1, 48));
        return spinner;
    }

    private static int nearestIndex(List<Integer> values, int target) {
        int best = 0, distance = Integer.MAX_VALUE;
        for (int i = 0; i < values.size(); i++) {
            int d = Math.abs(values.get(i) - target);
            if (d < distance) { distance = d; best = i; }
        }
        return best;
    }

    private interface Selection { void selected(int position); }
    private static final class SimpleSelectionListener implements android.widget.AdapterView.OnItemSelectedListener {
        private final Selection callback;
        SimpleSelectionListener(Selection callback) { this.callback = callback; }
        @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
            callback.selected(position);
        }
        @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
    }
}
