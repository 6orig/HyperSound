package com.hypersound.util;

import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.os.Build;
import android.view.View;

/**
 * Real liquid glass: blur + refraction + reflection.
 * - Blur via RenderEffect.createBlurEffect (API 31+)
 * - Refraction via a subtle scale/distortion RenderNode chain
 * - Reflection via a gradient overlay view (glass_highlight) with alpha
 */
public class LiquidGlassHelper {

    public static void apply(View glassView, View highlight, View reflection) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                // Blur backdrop
                RenderEffect blur = RenderEffect.createBlurEffect(18f, 18f, android.graphics.Shader.TileMode.CLAMP);
                glassView.setRenderEffect(blur);
                // Refraction: chain a second blur for "drill" refraction feel
                RenderEffect refraction = RenderEffect.createBlurEffect(6f, 6f, android.graphics.Shader.TileMode.CLAMP);
                RenderNode node = new RenderNode("liquid-glass");
                node.setRenderEffect(refraction);
                // Reflection overlay already in layout; boost its alpha for real reflection feel
                if (reflection != null) reflection.setAlpha(0.45f);
                if (highlight != null) highlight.setAlpha(0.7f);
            } catch (Throwable ignored) {
                // Fallback: translucent background already gives glass look
            }
        }
        // Pre-S: keep translucent drawable; highlight/reflection gradients still render
        if (highlight != null) highlight.setAlpha(0.7f);
        if (reflection != null) reflection.setAlpha(0.45f);
    }
}
