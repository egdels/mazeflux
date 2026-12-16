package de.mazeflux.android;

import android.app.Activity;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.HapticFeedbackConstants;
import android.view.View;

import de.mazeflux.core.haptics.HapticEffect;
import de.mazeflux.core.haptics.Haptics;

/**
 * Haptic feedback via {@link View#performHapticFeedback(int)}. Unlike
 * vibrating through the vibrator service this requires no Android
 * permission, and it follows the user's system setting for touch
 * feedback.
 *
 * Many budget devices only have a simple vibration motor without the
 * predefined click effects; there the expressive constants (CONFIRM,
 * REJECT, ...) are silently ignored. On such devices hits and level
 * completion fall back to LONG_PRESS, the only feedback every device
 * plays.
 */
final class AndroidHaptics implements Haptics {

    private final Activity activity;
    private final boolean richEffects;
    private final boolean hasVibrator;

    AndroidHaptics(Activity activity) {
        this.activity = activity;
        this.richEffects = supportsRichEffects(activity);
        Vibrator vibrator = activity.getSystemService(Vibrator.class);
        this.hasVibrator = vibrator != null && vibrator.hasVibrator();
    }

    @Override
    public boolean available() {
        return hasVibrator;
    }

    @Override
    public void perform(HapticEffect effect) {
        int constant = constantFor(effect, richEffects);
        // Views must only be touched on the UI thread; game events
        // arrive on the render thread.
        activity.runOnUiThread(() ->
                activity.getWindow().getDecorView().performHapticFeedback(constant));
    }

    private static boolean supportsRichEffects(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return false;
        }
        // Querying effect support needs no permission.
        Vibrator vibrator = activity.getSystemService(Vibrator.class);
        return vibrator != null && vibrator.areAllEffectsSupported(
                VibrationEffect.EFFECT_CLICK, VibrationEffect.EFFECT_DOUBLE_CLICK,
                VibrationEffect.EFFECT_TICK) == Vibrator.VIBRATION_EFFECT_SUPPORT_YES;
    }

    private static int constantFor(HapticEffect effect, boolean richEffects) {
        switch (effect) {
            case HIT:
                return richEffects ? HapticFeedbackConstants.REJECT
                        : HapticFeedbackConstants.LONG_PRESS;
            case SUCCESS:
                return richEffects ? HapticFeedbackConstants.CONFIRM
                        : HapticFeedbackConstants.LONG_PRESS;
            default:
                // A subtle tick only where the device can play it.
                return HapticFeedbackConstants.CLOCK_TICK;
        }
    }
}
