package com.hypersound.util;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/** Every click triggers a polished animation. */
public class AnimationHelper {

    public static void bounce(View v) {
        if (v == null) return;
        v.animate().cancel();
        ObjectAnimator sx = ObjectAnimator.ofFloat(v, "scaleX", 1f, 0.88f, 1.08f, 1f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(v, "scaleY", 1f, 0.88f, 1.08f, 1f);
        AnimatorSet set = new AnimatorSet();
        set.playTogether(sx, sy);
        set.setDuration(320);
        set.setInterpolator(new OvershootInterpolator(2.2f));
        set.start();
    }

    public static void springIn(View v) {
        if (v == null) return;
        v.setAlpha(0f);
        v.setScaleX(0.6f);
        v.setScaleY(0.6f);
        v.setTranslationY(40f);
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setDuration(420).setInterpolator(new OvershootInterpolator(1.4f)).start();
    }

    public static void fadeSlide(View v, boolean up) {
        if (v == null) return;
        v.animate().cancel();
        v.animate().alpha(1f).translationY(0f)
                .setDuration(280).setInterpolator(new DecelerateInterpolator()).start();
    }

    public static void pulse(View v) {
        if (v == null) return;
        AnimatorSet set = new AnimatorSet();
        ObjectAnimator a1 = ObjectAnimator.ofFloat(v, "scaleX", 1f, 1.12f, 1f);
        ObjectAnimator a2 = ObjectAnimator.ofFloat(v, "scaleY", 1f, 1.12f, 1f);
        a1.setDuration(180); a2.setDuration(180);
        set.playTogether(a1, a2);
        set.start();
    }
}
