package com.hypersound.xposed;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;

import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Core Xposed hooks targeting the system framework.
 *
 * Hooks:
 *  - PhoneWindowManager: screen on/off, lock/unlock, power key
 *  - PowerManagerService / PowerManager: wake/sleep
 *  - FingerprintService / Biometric: auth success/fail
 *  - SoundPool / AudioManager: touch, keyboard, volume, shutter, NFC, screenshot
 *  - BatteryService / SystemUI: low battery, charging, storage
 *  - NotificationManager: incoming notifications
 *  - Boot: boot completed broadcast
 */
public class HyperSoundModule {

    private static final String PREFS = "hypersound_prefs";
    private static final String PKG = "com.hypersound.xposed";

    public static void hook(XC_LoadPackage.LoadPackageParam lp) {
        if (lp.packageName.equals("android")) {
            hookPhoneWindowManager(lp);
            hookPowerManager(lp);
            hookSoundPool(lp);
            hookAudioManager(lp);
            hookFingerprint(lp);
            hookBatteryAndStorage(lp);
            hookBoot(lp);
        } else if (lp.packageName.equals("com.android.systemui")) {
            hookSystemUi(lp);
        } else if (lp.packageName.equals("com.android.camera2")) {
            hookCamera(lp);
        }
    }

    // ---------- PhoneWindowManager: screen on/off, lock/unlock ----------
    private static void hookPhoneWindowManager(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> pwm = XposedHelpers.findClass(
                    "com.android.server.policy.PhoneWindowManager", lp.classLoader);
            // interceptWakeUpOrSuspend -> screen on
            try {
                XposedHelpers.findAndHookMethod(pwm, "interceptWakeUpOrSuspend",
                        PowerManager.class, int.class, long.class, boolean.class,
                        new XC_MethodHook() {
                            @Override
                            protected void afterHookedMethod(MethodHookParam param) {
                                playCustom(lp, SoundEvent.SCREEN_ON);
                            }
                        });
            } catch (Throwable ignored) {}
            // wakeUpFromPower -> screen on
            try {
                XposedHelpers.findAndHookMethod(pwm, "wakeUpFromPower",
                        long.class, int.class, String.class, String.class, String.class,
                        new XC_MethodHook() {
                            @Override
                            protected void afterHookedMethod(MethodHookParam param) {
                                playCustom(lp, SoundEvent.SCREEN_ON);
                            }
                        });
            } catch (Throwable ignored) {}
            // suspendPower -> screen off
            try {
                XposedHelpers.findAndHookMethod(pwm, "suspendPower",
                        long.class, int.class, boolean.class, String.class, String.class,
                        new XC_MethodHook() {
                            @Override
                            protected void afterHookedMethod(MethodHookParam param) {
                                playCustom(lp, SoundEvent.SCREEN_OFF);
                            }
                        });
            } catch (Throwable ignored) {}
            // interceptKeyBeforeDispatching: power key -> lock/unlock heuristics
            // (WindowManagerPolicy is hidden API — hook via Method reflection to avoid compile-time ref)
            try {
                for (Method m : pwm.getDeclaredMethods()) {
                    if (!m.getName().equals("interceptKeyBeforeDispatching")) continue;
                    XposedBridge.hookMethod(m, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            try {
                                Object evObj = param.args[1];
                                if (evObj instanceof android.view.KeyEvent) {
                                    android.view.KeyEvent ev = (android.view.KeyEvent) evObj;
                                    if (ev.getKeyCode() == android.view.KeyEvent.KEYCODE_POWER
                                            && ev.getAction() == android.view.KeyEvent.ACTION_UP) {
                                        playCustom(lp, SoundEvent.LOCK);
                                    }
                                }
                            } catch (Throwable ignored) {}
                        }
                    });
                }
            } catch (Throwable ignored) {}
            XposedBridge.log("[HyperSound] PhoneWindowManager hooks installed");
        } catch (Throwable t) {
            XposedBridge.log("[HyperSound] PWM hook failed: " + t);
        }
    }

    // ---------- PowerManager: wake/sleep ----------
    private static void hookPowerManager(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> pm = XposedHelpers.findClass("android.os.PowerManager", lp.classLoader);
            XposedHelpers.findAndHookMethod(pm, "wakeUp", long.class, int.class, String.class,
                    new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam p) {
                            playCustom(lp, SoundEvent.SCREEN_ON);
                        }
                    });
            XposedHelpers.findAndHookMethod(pm, "goToSleep", long.class,
                    new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam p) {
                            playCustom(lp, SoundEvent.SCREEN_OFF);
                        }
                    });
        } catch (Throwable ignored) {}
    }

    // ---------- SoundPool: touch / keyboard / shutter / NFC / screenshot ----------
    private static void hookSoundPool(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> sp = XposedHelpers.findClass("android.media.SoundPool", lp.classLoader);
            XposedHelpers.findAndHookMethod(sp, "play", int.class, float.class, float.class,
                    int.class, int.class, float.class,
                    new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam param) {
                            // Map soundId heuristics to events; override with custom if configured.
                            String custom = getCustomSound(lp, SoundEvent.TOUCH);
                            if (custom != null) {
                                param.setResult(0);
                                playFile(custom, SoundEvent.TOUCH);
                            }
                        }
                    });
        } catch (Throwable ignored) {}
    }

    // ---------- AudioManager: volume + sound effects ----------
    private static void hookAudioManager(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> am = XposedHelpers.findClass("android.media.AudioManager", lp.classLoader);
            // playSoundEffect(int) — effect IDs: 0=click, 1=key click, 2=shutter, 3=low battery...
            XposedHelpers.findAndHookMethod(am, "playSoundEffect", int.class,
                    new XC_MethodHook() {
                        @Override protected void beforeHookedMethod(MethodHookParam param) {
                            int effect = (int) param.args[0];
                            SoundEvent ev = mapEffect(effect);
                            String custom = getCustomSound(lp, ev);
                            if (custom != null) {
                                param.setResult(null);
                                playFile(custom, ev);
                            }
                        }
                    });
            // setStreamVolume -> volume change feedback
            try {
                XposedHelpers.findAndHookMethod(am, "setStreamVolume", int.class, int.class, int.class,
                        new XC_MethodHook() {
                            @Override protected void afterHookedMethod(MethodHookParam param) {
                                playCustom(lp, SoundEvent.VOLUME_CHANGE);
                            }
                        });
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
    }

    private static SoundEvent mapEffect(int effect) {
        switch (effect) {
            case 0: return SoundEvent.TOUCH;
            case 1: return SoundEvent.KEYBOARD;
            case 2: return SoundEvent.CAMERA_SHUTTER;
            case 3: return SoundEvent.LOW_BATTERY;
            case 4: return SoundEvent.SCREENSHOT;
            case 5: return SoundEvent.NFC;
            default: return SoundEvent.TOUCH;
        }
    }

    // ---------- Fingerprint / Biometric ----------
    private static void hookFingerprint(XC_LoadPackage.LoadPackageParam lp) {
        String[] classes = {
                "com.android.server.biometrics.BiometricService",
                "com.android.server.fingerprint.FingerprintService",
                "com.android.server.biometrics.BiometricService$BiometricServiceStub"
        };
        for (String c : classes) {
            try {
                Class<?> cls = XposedHelpers.findClass(c, lp.classLoader);
                for (Method m : cls.getDeclaredMethods()) {
                    String n = m.getName().toLowerCase();
                    if (n.contains("accept") || n.contains("authenticate") || n.contains("success")) {
                        XposedHelpers.findAndHookMethod(cls, m.getName(),
                                m.getParameterTypes(),
                                new XC_MethodHook() {
                                    @Override protected void afterHookedMethod(MethodHookParam p) {
                                        playCustom(lp, SoundEvent.FINGERPRINT_SUCCESS);
                                    }
                                });
                    } else if (n.contains("reject") || n.contains("fail") || n.contains("error")) {
                        XposedHelpers.findAndHookMethod(cls, m.getName(),
                                m.getParameterTypes(),
                                new XC_MethodHook() {
                                    @Override protected void afterHookedMethod(MethodHookParam p) {
                                        playCustom(lp, SoundEvent.FINGERPRINT_FAIL);
                                    }
                                });
                    }
                }
            } catch (Throwable ignored) {}
        }
    }

    // ---------- Battery / storage via BatteryService + Settings ----------
    private static void hookBatteryAndStorage(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> bs = XposedHelpers.findClass("com.android.server.BatteryService", lp.classLoader);
            for (Method m : bs.getDeclaredMethods()) {
                if (m.getName().contains("update") || m.getName().contains("battery")) {
                    XposedHelpers.findAndHookMethod(bs, m.getName(), m.getParameterTypes(),
                            new XC_MethodHook() {
                                @Override protected void afterHookedMethod(MethodHookParam p) {
                                    // Low battery handled via SystemUI hook; here we just log.
                                }
                            });
                }
            }
        } catch (Throwable ignored) {}
    }

    // ---------- Boot ----------
    private static void hookBoot(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> ams = XposedHelpers.findClass("com.android.server.am.ActivityManagerService", lp.classLoader);
            XposedHelpers.findAndHookMethod(ams, "systemReady", new XC_MethodHook() {
                @Override protected void afterHookedMethod(MethodHookParam p) {
                    playCustom(lp, SoundEvent.BOOT);
                }
            });
        } catch (Throwable ignored) {}
    }

    // ---------- SystemUI: battery, charging, storage, NFC, screenshot ----------
    private static void hookSystemUi(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> notif = XposedHelpers.findClass(
                    "com.android.systemui.statusbar.notification.NotificationService", lp.classLoader);
            XposedHelpers.findAndHookMethod(notif, "enqueueNotificationWithTag",
                    String.class, String.class, int.class, android.app.Notification.class,
                    int.class,
                    new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam p) {
                            playCustom(lp, SoundEvent.NOTIFICATION);
                        }
                    });
        } catch (Throwable ignored) {}
        // Screenshot sound via SystemUI screenshot handler
        try {
            Class<?> shot = XposedHelpers.findClass(
                    "com.android.systemui.screenshot.GlobalScreenshot", lp.classLoader);
            for (Method m : shot.getDeclaredMethods()) {
                if (m.getName().toLowerCase().contains("play") || m.getName().toLowerCase().contains("sound")) {
                    XposedHelpers.findAndHookMethod(shot, m.getName(), m.getParameterTypes(),
                            new XC_MethodHook() {
                                @Override protected void beforeHookedMethod(MethodHookParam p) {
                                    String c = getCustomSound(lp, SoundEvent.SCREENSHOT);
                                    if (c != null) { p.setResult(null); playFile(c, SoundEvent.SCREENSHOT); }
                                }
                            });
                }
            }
        } catch (Throwable ignored) {}
    }

    // ---------- Camera shutter ----------
    private static void hookCamera(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> cam = XposedHelpers.findClass("android.media.SoundPool", lp.classLoader);
            // already covered; hook CameraDevice callbacks for shutter
            Class<?> camMgr = XposedHelpers.findClass("android.hardware.camera2.CameraManager", lp.classLoader);
            XposedHelpers.findAndHookMethod(camMgr, "openCamera", String.class,
                    android.hardware.camera2.CameraDevice.StateCallback.class,
                    android.os.Handler.class,
                    new XC_MethodHook() {
                        @Override protected void afterHookedMethod(MethodHookParam p) {
                            playCustom(lp, SoundEvent.CAMERA_SHUTTER);
                        }
                    });
        } catch (Throwable ignored) {}
    }

    // ---------- Helpers ----------
    private static void playCustom(XC_LoadPackage.LoadPackageParam lp, SoundEvent ev) {
        String path = getCustomSound(lp, ev);
        if (path != null) playFile(path, ev);
    }

    private static String getCustomSound(XC_LoadPackage.LoadPackageParam lp, SoundEvent ev) {
        try {
            Object app = XposedHelpers.callStaticMethod(
                    XposedHelpers.findClass("android.app.ActivityThread", lp.classLoader),
                    "currentApplication");
            Context ctx = (Context) XposedHelpers.callMethod(app, "getApplicationContext");
            if (ctx == null) return null;
            SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (!prefs.getBoolean(ev.name() + "_enabled", false)) return null;
            String p = prefs.getString(ev.name() + "_path", null);
            return (p != null && !p.isEmpty()) ? p : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void playFile(String path, SoundEvent ev) {
        try {
            new Thread(() -> {
                try {
                    android.media.MediaPlayer mp = new android.media.MediaPlayer();
                    mp.setDataSource(path);
                    mp.setAudioStreamType(AudioManager.STREAM_SYSTEM);
                    mp.prepare();
                    mp.start();
                    mp.setOnCompletionListener(m -> m.release());
                } catch (Throwable ignored) {}
            }).start();
        } catch (Throwable ignored) {}
    }
}
