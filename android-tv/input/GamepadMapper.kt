package com.ahlikomputer.esp8bit.input

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent

/**
 * Platform-neutral controls consumed by the emulator adapter.
 * The adapter deliberately does not know whether the selected core is Atari,
 * NES, or SMS; each core keeps its existing mapping.
 */
enum class PadButton { UP, DOWN, LEFT, RIGHT, A, B, START, SELECT, MENU, RESET }

fun interface PadSink {
    fun button(button: PadButton, pressed: Boolean)
}

/**
 * Android TV / Google TV gamepad mapper.
 * Supports Bluetooth HID controllers exposed through Android InputDevice.
 */
class GamepadMapper(private val sink: PadSink) {
    private val lastAxis = mutableMapOf<Int, Boolean>()

    fun accepts(device: InputDevice?): Boolean =
        device != null && (device.sources and InputDevice.SOURCE_GAMEPAD) != 0

    fun onKey(event: KeyEvent): Boolean {
        if (!accepts(event.device)) return false
        val button = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> PadButton.UP
            KeyEvent.KEYCODE_DPAD_DOWN -> PadButton.DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> PadButton.LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> PadButton.RIGHT
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_ENTER -> PadButton.A
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BACK -> PadButton.B
            KeyEvent.KEYCODE_BUTTON_START,
            KeyEvent.KEYCODE_DPAD_CENTER -> PadButton.START
            KeyEvent.KEYCODE_BUTTON_SELECT,
            KeyEvent.KEYCODE_MENU -> PadButton.SELECT
            KeyEvent.KEYCODE_BUTTON_MODE -> PadButton.MENU
            KeyEvent.KEYCODE_BUTTON_X -> PadButton.RESET
            else -> return false
        }
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount > 0) return true
        sink.button(button, event.action == KeyEvent.ACTION_DOWN)
        return true
    }

    fun onMotion(event: MotionEvent): Boolean {
        if (!accepts(event.device)) return false
        val x = axis(event, MotionEvent.AXIS_X, MotionEvent.AXIS_HAT_X)
        val y = axis(event, MotionEvent.AXIS_Y, MotionEvent.AXIS_HAT_Y)
        emitAxis(MotionEvent.AXIS_X, x, PadButton.LEFT, PadButton.RIGHT)
        emitAxis(MotionEvent.AXIS_Y, y, PadButton.UP, PadButton.DOWN)
        return true
    }

    private fun axis(event: MotionEvent, primary: Int, fallback: Int): Float {
        val value = event.getAxisValue(primary)
        return if (value != 0f || event.getAxisValue(fallback) == 0f) value
        else event.getAxisValue(fallback)
    }

    private fun emitAxis(axis: Int, value: Float, negative: PadButton, positive: PadButton) {
        val negativePressed = value < -AXIS_DEAD_ZONE
        val positivePressed = value > AXIS_DEAD_ZONE
        val previousNegative = lastAxis[axis * 2] ?: false
        val previousPositive = lastAxis[axis * 2 + 1] ?: false
        if (negativePressed != previousNegative) sink.button(negative, negativePressed)
        if (positivePressed != previousPositive) sink.button(positive, positivePressed)
        lastAxis[axis * 2] = negativePressed
        lastAxis[axis * 2 + 1] = positivePressed
    }

    companion object { private const val AXIS_DEAD_ZONE = 0.25f }
}
