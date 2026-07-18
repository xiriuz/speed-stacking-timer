package com.xiriuz.speedstackingtimer

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private enum class State { IDLE, ARMING, READY, RUNNING, STOPPED }

    private var state = State.IDLE
    private var leftDown = false
    private var rightDown = false
    private var startElapsed = 0L
    private var finalMs = 0L
    private var bestMs = Long.MAX_VALUE

    private val handler = Handler(Looper.getMainLooper())

    private lateinit var timerText: TextView
    private lateinit var hintText: TextView
    private lateinit var bestText: TextView
    private lateinit var statusLight: View
    private lateinit var leftPad: View
    private lateinit var rightPad: View

    private val armRunnable = Runnable {
        if (state == State.ARMING && leftDown && rightDown) {
            setState(State.READY)
        }
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (state == State.RUNNING) {
                timerText.text = formatMs(SystemClock.elapsedRealtime() - startElapsed)
                handler.postDelayed(this, 16L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        timerText = findViewById(R.id.timerText)
        hintText = findViewById(R.id.hintText)
        bestText = findViewById(R.id.bestText)
        statusLight = findViewById(R.id.statusLight)
        leftPad = findViewById(R.id.leftPad)
        rightPad = findViewById(R.id.rightPad)

        bindPad(leftPad, isLeft = true)
        bindPad(rightPad, isLeft = false)

        findViewById<TextView>(R.id.resetButton).setOnClickListener {
            handler.removeCallbacks(armRunnable)
            finalMs = 0L
            setState(State.IDLE)
        }

        setState(State.IDLE)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun bindPad(pad: View, isLeft: Boolean) {
        pad.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> onPadChanged(isLeft, true)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> onPadChanged(isLeft, false)
            }
            true
        }
    }

    private fun onPadChanged(isLeft: Boolean, down: Boolean) {
        if (isLeft) leftDown = down else rightDown = down
        val both = leftDown && rightDown
        val none = !leftDown && !rightDown

        when (state) {
            State.IDLE, State.STOPPED -> if (both) {
                setState(State.ARMING)
                handler.postDelayed(armRunnable, ARM_HOLD_MS)
            }
            State.ARMING -> if (!both) {
                handler.removeCallbacks(armRunnable)
                setState(if (finalMs > 0) State.STOPPED else State.IDLE)
            }
            State.READY -> if (none) {
                startElapsed = SystemClock.elapsedRealtime()
                setState(State.RUNNING)
            }
            State.RUNNING -> if (both) {
                finalMs = SystemClock.elapsedRealtime() - startElapsed
                if (finalMs < bestMs) bestMs = finalMs
                setState(State.STOPPED)
            }
        }
    }

    private fun setState(newState: State) {
        state = newState
        when (newState) {
            State.IDLE -> {
                timerText.text = formatMs(0)
                timerText.setTextColor(color(R.color.timer_normal))
                hintText.text = getString(R.string.hint_idle)
                light(R.color.light_off)
                pads(R.color.pad_idle)
            }
            State.ARMING -> {
                hintText.text = getString(R.string.hint_arming)
                light(R.color.light_arming)
                pads(R.color.pad_arming)
            }
            State.READY -> {
                finalMs = 0L
                timerText.text = formatMs(0)
                timerText.setTextColor(color(R.color.timer_normal))
                hintText.text = getString(R.string.hint_ready)
                light(R.color.light_ready)
                pads(R.color.pad_ready)
            }
            State.RUNNING -> {
                hintText.text = getString(R.string.hint_running)
                light(R.color.light_running)
                pads(R.color.pad_idle)
                handler.post(tickRunnable)
            }
            State.STOPPED -> {
                timerText.text = formatMs(finalMs)
                timerText.setTextColor(color(R.color.timer_stopped))
                hintText.text = getString(R.string.hint_stopped)
                light(R.color.light_stopped)
                pads(R.color.pad_stopped)
                if (bestMs != Long.MAX_VALUE) {
                    bestText.text = getString(R.string.best_format, formatMs(bestMs))
                }
            }
        }
    }

    private fun light(colorRes: Int) {
        statusLight.backgroundTintList = ColorStateList.valueOf(color(colorRes))
    }

    private fun pads(colorRes: Int) {
        val tint = ColorStateList.valueOf(color(colorRes))
        leftPad.backgroundTintList = tint
        rightPad.backgroundTintList = tint
    }

    private fun color(res: Int) = ContextCompat.getColor(this, res)

    private fun formatMs(ms: Long): String {
        val totalSec = ms / 1000
        val millis = ms % 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        return if (min > 0) {
            String.format("%d:%02d.%03d", min, sec, millis)
        } else {
            String.format("%d.%03d", sec, millis)
        }
    }

    companion object {
        private const val ARM_HOLD_MS = 500L
    }
}
