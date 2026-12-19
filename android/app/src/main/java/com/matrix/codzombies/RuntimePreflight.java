package com.matrix.codzombies;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import java.util.Locale;

/** Read-only gate for planning a separate Windows compatibility-runtime test. */
public final class RuntimePreflight {
    private RuntimePreflight() {}

    public static String inspect(Activity activity) {
        StringBuilder out = new StringBuilder();
        out.append("WINDOWS x64 RUNTIME PREFLIGHT\n");
        out.append("PROCESS ABI: ").append(Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "UNKNOWN").append('\n');
        boolean arm64 = false;
        for (String abi : Build.SUPPORTED_ABIS) if ("arm64-v8a".equals(abi)) arm64 = true;
        out.append("ARM64 TRANSLATION HOST: ").append(arm64 ? "AVAILABLE" : "NOT DETECTED").append('\n');

        PackageManager pm = activity.getPackageManager();
        boolean vulkanFeature = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL);
        boolean vulkanVersion = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION);
        out.append("VULKAN HARDWARE FEATURE: ").append(vulkanFeature ? "YES" : "NOT REPORTED").append('\n');
        out.append("VULKAN VERSION FEATURE: ").append(vulkanVersion ? "YES" : "NOT REPORTED").append('\n');

        ActivityManager am = (ActivityManager) activity.getSystemService(Activity.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        if (am != null) am.getMemoryInfo(memory);
        out.append(String.format(Locale.US, "AVAILABLE RAM: %.2f GB\n", memory.availMem / 1073741824.0));

        StatFs stat = new StatFs(Environment.getDataDirectory().getAbsolutePath());
        out.append(String.format(Locale.US, "FREE INTERNAL STORAGE: %.2f GB\n", stat.getAvailableBytes() / 1073741824.0));

        out.append("RUNTIME PACKAGE: NOT INSTALLED BY MATRIX\n");
        out.append("GAME PROCESS TEST: NOT RUN\n");
        out.append("GRAPHICS BACKEND TEST: NOT RUN\n");
        out.append("RESULT: DEVICE CAPABILITIES ONLY — NOT A GAME COMPATIBILITY CERTIFICATE");
        return out.toString();
    }
}
