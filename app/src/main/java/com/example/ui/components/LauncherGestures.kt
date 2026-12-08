package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import com.example.launcher.LauncherHaptics

/**
 * Unified Compose `pointerInput` gesture handling system for Indradhanush Launcher,
 * paired with Android [android.view.HapticFeedbackConstants] tactile vibration feedback.
 *
 * Supports:
 * - Swipe Up: Open App Drawer (configurable)
 * - Swipe Down: Expand Notifications or Universal Search (configurable)
 * - Two-Finger Pinch: Open Launcher Settings / Customization (configurable)
 * - Double Tap on empty workspace: Lock Screen (configurable)
 * - Long Press on empty workspace: Open Quick Customization panel
 */
fun Modifier.launcherHomeGestures(
    enabled: Boolean,
    swipeThresholdPx: Float = 88f,
    pinchZoomThreshold: Float = 0.78f,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onPinch: () -> Unit
): Modifier = composed {
    val view = LocalView.current
    this
        .pointerInput(enabled, pinchZoomThreshold) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var cumulativeZoom = 1f
                var pinchDispatched = false
                do {
                    val event = awaitPointerEvent()
                    if (event.changes.size >= 2) {
                        val zoomChange = event.calculateZoom()
                        cumulativeZoom *= zoomChange
                        if (cumulativeZoom <= pinchZoomThreshold && !pinchDispatched) {
                            pinchDispatched = true
                            LauncherHaptics.performGestureTrigger(view)
                            onPinch()
                        }
                    }
                } while (event.changes.any { it.pressed })
            }
        }
        .pointerInput(enabled, swipeThresholdPx) {
            if (!enabled) return@pointerInput
            var accumulatedDragY = 0f
            detectVerticalDragGestures(
                onDragStart = { accumulatedDragY = 0f },
                onVerticalDrag = { _, dragAmount ->
                    accumulatedDragY += dragAmount
                },
                onDragCancel = { accumulatedDragY = 0f },
                onDragEnd = {
                    when {
                        accumulatedDragY < -swipeThresholdPx -> {
                            LauncherHaptics.performGestureTrigger(view)
                            onSwipeUp()
                        }
                        accumulatedDragY > swipeThresholdPx -> {
                            LauncherHaptics.performGestureTrigger(view)
                            onSwipeDown()
                        }
                    }
                    accumulatedDragY = 0f
                }
            )
        }
}

/**
 * Swipe-down gesture for the App Drawer handle bar to dismiss the drawer with haptic confirmation.
 */
fun Modifier.drawerDismissGesture(
    dismissThresholdPx: Float = 72f,
    onDismiss: () -> Unit
): Modifier = composed {
    val view = LocalView.current
    this.pointerInput(dismissThresholdPx) {
        var accumulatedDragY = 0f
        detectVerticalDragGestures(
            onDragStart = { accumulatedDragY = 0f },
            onVerticalDrag = { _, dragAmount ->
                accumulatedDragY += dragAmount
            },
            onDragCancel = { accumulatedDragY = 0f },
            onDragEnd = {
                if (accumulatedDragY > dismissThresholdPx) {
                    LauncherHaptics.performGestureComplete(view)
                    onDismiss()
                }
                accumulatedDragY = 0f
            }
        )
    }
}

/**
 * Empty workspace tap gestures: single tap to exit edit mode, double-tap to lock screen,
 * and long-press to launch quick home customization with haptic feedback.
 */
fun Modifier.launcherWorkspaceTapGestures(
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    onLongPress: () -> Unit
): Modifier = composed {
    val view = LocalView.current
    this.pointerInput(Unit) {
        detectTapGestures(
            onTap = { onTap() },
            onDoubleTap = {
                LauncherHaptics.performGestureTrigger(view)
                onDoubleTap()
            },
            onLongPress = {
                LauncherHaptics.performIconLongPress(view)
                onLongPress()
            }
        )
    }
}
