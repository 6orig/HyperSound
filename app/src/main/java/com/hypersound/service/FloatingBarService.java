package com.hypersound.service;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;

import com.hypersound.xposed.R;
import com.hypersound.ui.MainActivity;
import com.hypersound.util.AnimationHelper;
import com.hypersound.util.LiquidGlassHelper;

/** Floating bar with real liquid glass, refraction and reflection. */
public class FloatingBarService extends Service {

    private WindowManager wm;
    private View bar;
    private WindowManager.LayoutParams params;
    private float startX, startY;
    private int startParamsX, startParamsY;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        bar = LayoutInflater.from(this).inflate(R.layout.floating_bar, null);
        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 60; params.y = 300;
        wm.addView(bar, params);

        LiquidGlassHelper.apply(bar.findViewById(R.id.glassBlur),
                bar.findViewById(R.id.glassHighlight),
                bar.findViewById(R.id.glassReflection));

        AnimationHelper.springIn(bar);

        wire(R.id.btnLock, () -> trigger("lock"));
        wire(R.id.btnUnlock, () -> trigger("unlock"));
        wire(R.id.btnScreenOn, () -> trigger("screen_on"));
        wire(R.id.btnScreenOff, () -> trigger("screen_off"));
        wire(R.id.btnFingerprint, () -> trigger("fingerprint"));
        wire(R.id.btnSettings, () -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });

        bar.findViewById(R.id.barContent).setOnTouchListener((v, e) -> {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startX = e.getRawX(); startY = e.getRawY();
                    startParamsX = params.x; startParamsY = params.y;
                    return false;
                case MotionEvent.ACTION_MOVE:
                    params.x = startParamsX + (int) (e.getRawX() - startX);
                    params.y = startParamsY + (int) (e.getRawY() - startY);
                    wm.updateViewLayout(bar, params);
                    return false;
            }
            return false;
        });
    }

    private void wire(int id, Runnable action) {
        ImageButton b = bar.findViewById(id);
        b.setOnClickListener(v -> {
            AnimationHelper.bounce(v);
            AnimationHelper.pulse(bar);
            action.run();
        });
    }

    private void trigger(String action) {
        // Broadcast to module / play preview via prefs
        Intent i = new Intent("com.hypersound.TRIGGER");
        i.putExtra("action", action);
        sendBroadcast(i);
    }

    @Override public void onDestroy() {
        super.onDestroy();
        if (bar != null && wm != null) try { wm.removeView(bar); } catch (Throwable ignored) {}
    }
}
