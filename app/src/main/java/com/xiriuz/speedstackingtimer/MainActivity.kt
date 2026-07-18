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

    // 0.초기(회색) → 두손 터치 → 1.Ready(초록) → 2초 유지 → 2.Set(빨강)
    // → 손을 떼면 → 3.Go(빨강, 타이머) → 두손 터치 → 4.종료(노랑) → 두손 터치 → Ready
    private enum class State { IDLE, READY, SET, GO, FINISH }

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
    private lateinit var stageChip: TextView
    private lateinit var leftPad: View
    private lateinit var rightPad: View

    private val setRunnable = Runnable {
        if (state == State.READY && leftDown && rightDown) {
            setState(State.SET)
        }
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (state == State.GO) {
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
        stageChip = findViewById(R.id.stageChip)
        leftPad = findViewById(R.id.leftPad)
        rightPad = findViewById(R.id.rightPad)

        bindPad(leftPad, isLeft = true)
        bindPad(rightPad, isLeft = false)

        findViewById<TextView>(R.id.resetButton).setOnClickListener {
            handler.removeCallbacks(setRunnable)
            finalMs = 0L
            timerText.text = formatMs(0)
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
            State.IDLE, State.FINISH -> if (both) {
                setState(State.READY)
                handler.postDelayed(setRunnable, SET_HOLD_MS)
            }
            State.READY -> if (!both) {
                handler.removeCallbacks(setRunnable)
                setState(State.IDLE)
            }
            State.SET -> if (none) {
                startElapsed = SystemClock.elapsedRealtime()
                setState(State.GO)
            }
            State.GO -> if (both) {
                finalMs = SystemClock.elapsedRealtime() - startElapsed
                if (finalMs < bestMs) bestMs = finalMs
                setState(State.FINISH)
            }
        }
    }

    private fun setState(newState: State) {
        state = newState
        when (newState) {
            State.IDLE -> {
                timerText.setTextColor(color(R.color.timer_normal))
                hintText.text = getString(R.string.hint_idle)
                chip(R.string.stage_idle, R.color.light_idle)
                pads(R.color.pad_idle)
            }
            State.READY -> {
                hintText.text = getString(R.string.hint_ready)
                chip(R.string.stage_ready, R.color.light_ready)
                pads(R.color.pad_ready)
            }
            State.SET -> {
                finalMs = 0L
                timerText.text = formatMs(0)
                timerText.setTextColor(color(R.color.timer_normal))
                hintText.text = getString(R.string.hint_set)
                chip(R.string.stage_set, R.color.light_set)
                pads(R.color.pad_set)
            }
            State.GO -> {
                hintText.text = getString(R.string.hint_go)
                chip(R.string.stage_go, R.color.light_go)
                pads(R.color.pad_go)
                handler.post(tickRunnable)
            }
            State.FINISH -> {
                timerText.text = formatMs(finalMs)
                timerText.setTextColor(color(R.color.timer_finish))
                hintText.text = getString(R.string.hint_finish)
                chip(R.string.stage_finish, R.color.light_finish)
                pads(R.color.pad_finish)
                if (bestMs != Long.MAX_VALUE) {
                    bestText.text = getString(R.string.best_format, formatMs(bestMs))
                }
            }
        }
    }

    private fun chip(textRes: Int, colorRes: Int) {
        stageChip.setText(textRes)
        stageChip.backgroundTintList = ColorStateList.valueOf(color(colorRes))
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
        private const val SET_HOLD_MS = 2000L
    }
}
