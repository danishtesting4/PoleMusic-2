package com.atul.musicplayer.helper;

import android.animation.ValueAnimator;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Small, interruptible animations that honour Android's animator duration scale. */
public final class Motion {
    private Motion() { }

    public static boolean enabled(View view) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) return ValueAnimator.areAnimatorsEnabled();
        try {
            return Settings.Global.getFloat(view.getContext().getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f;
        } catch (SecurityException ignored) {
            return true;
        }
    }

    public static void reveal(View view) {
        view.animate().cancel();
        view.setVisibility(View.VISIBLE);
        if (!enabled(view)) { view.setAlpha(1f); view.setTranslationY(0f); return; }
        view.setAlpha(0f);
        view.setTranslationY(12f * view.getResources().getDisplayMetrics().density);
        view.animate().alpha(1f).translationY(0f).setDuration(240)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    public static void pulse(View view) {
        view.animate().cancel();
        if (!enabled(view)) { view.setScaleX(1f); view.setScaleY(1f); return; }
        view.setScaleX(.93f); view.setScaleY(.93f);
        view.animate().scaleX(1f).scaleY(1f).setDuration(180)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    public static void fadeTo(View view, float alpha) {
        view.animate().cancel();
        if (!enabled(view)) { view.setAlpha(alpha); return; }
        view.animate().alpha(alpha).setDuration(180).setInterpolator(new DecelerateInterpolator()).start();
    }
}
