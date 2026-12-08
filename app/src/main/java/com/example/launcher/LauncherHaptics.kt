package com.example.launcher

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Centralized Android haptic feedback helper backed by [HapticFeedbackConstants].
 * Provides distinct, system-consistent tactile signatures for App Drawer gestures,
 * icon taps, icon long-presses, drag/drop completions, and lightweight selection ticks.
 */
object LauncherHaptics {

    /**
     * Tactile cue when triggering a launcher gesture (e.g., swipe up to open App Drawer,
     * swipe down, two-finger pinch, or workspace double-tap).
     */
    fun performGestureTrigger(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_START
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    /**
     * Tactile cue when completing a gesture (e.g., dismissing the App Drawer via swipe
     * or snapping an icon into a grid cell).
     */
    fun performGestureComplete(view: View) {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_END
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /**
     * Crisp tactile tap feedback when interacting with an app or folder icon.
     */
    fun performIconTap(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    /**
     * Pronounced tactile feedback when long-pressing an icon or starting an icon drag.
     */
    fun performIconLongPress(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    /**
     * Subtle tick feedback for index rail scrubbing, category chips, search suggestions,
     * and crossing grid slots during drag.
     */
    fun performSelectionTick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
}
