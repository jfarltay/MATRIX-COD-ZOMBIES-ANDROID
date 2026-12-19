package com.matrix.codzombies;

import android.content.Context;
import android.content.pm.PackageManager;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.os.Build;
import android.os.SystemClock;
import android.opengl.GLES20;
import java.util.Arrays;

/** Read-only device capability probe; this does not start or emulate a Windows runtime. */
public final class DeviceProbe {
    private DeviceProbe() {}

    public static String inspect(Context context) {
        String renderer = "unavailable";
        String glVersion = "unavailable";
        EGLDisplay display = EGL14.EGL_NO_DISPLAY;
        EGLContext eglContext = EGL14.EGL_NO_CONTEXT;
        EGLSurface surface = EGL14.EGL_NO_SURFACE;
        try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
            int[] version = new int[2];
            if (display != EGL14.EGL_NO_DISPLAY && EGL14.eglInitialize(display, version, 0, version, 1)) {
                int[] configAttrs = {
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_NONE
                };
                EGLConfig[] configs = new EGLConfig[1];
                int[] count = new int[1];
                if (EGL14.eglChooseConfig(display, configAttrs, 0, configs, 0, 1, count, 0) && count[0] > 0) {
                    int[] contextAttrs = {EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE};
                    eglContext = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, contextAttrs, 0);
                    int[] surfaceAttrs = {EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE};
                    surface = EGL14.eglCreatePbufferSurface(display, configs[0], surfaceAttrs, 0);
                    if (eglContext != EGL14.EGL_NO_CONTEXT && surface != EGL14.EGL_NO_SURFACE &&
                        EGL14.eglMakeCurrent(display, surface, surface, eglContext)) {
                        String r = GLES20.glGetString(GLES20.GL_RENDERER);
                        String v = GLES20.glGetString(GLES20.GL_VERSION);
                        if (r != null) renderer = r;
                        if (v != null) glVersion = v;
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            try { if (display != EGL14.EGL_NO_DISPLAY) EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT); } catch (Throwable ignored) {}
            try { if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface); } catch (Throwable ignored) {}
            try { if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, eglContext); } catch (Throwable ignored) {}
            try { if (display != EGL14.EGL_NO_DISPLAY) EGL14.eglTerminate(display); } catch (Throwable ignored) {}
        }

        PackageManager pm = context.getPackageManager();
        boolean vkLevel = pm.hasSystemFeature("android.hardware.vulkan.level");
        boolean vkVersion = pm.hasSystemFeature("android.hardware.vulkan.version");
        String abis = Arrays.toString(Build.SUPPORTED_ABIS);
        return "DEVICE PREFLIGHT (READ ONLY)\nMODEL: " + Build.MANUFACTURER + " " + Build.MODEL +
            "\nANDROID: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")" +
            "\nSUPPORTED ABIs: " + abis +
            "\nOPENGL RENDERER: " + renderer +
            "\nOPENGL VERSION: " + glVersion +
            "\nVULKAN FEATURE FLAGS: level=" + vkLevel + ", version=" + vkVersion +
            "\nNOTE: flags do not prove a game-compatible Vulkan driver.";
    }
}
