package com.example.so

import android.app.TimePickerDialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.os.SystemClock
import android.widget.Button
import android.widget.Chronometer
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var chronometer: Chronometer
    private lateinit var btnStart: Button
    private lateinit var btnStop: Button
    private lateinit var btnReset: Button
    private lateinit var btnSettings: Button
    private lateinit var tvSleepStage: TextView
    private lateinit var tvSummary: TextView
    private lateinit var tvGoalStatus: TextView
    private lateinit var tvSleepEmoji: TextView

    private var isTracking = false
    private var goalHours = 8
    private var goalMinutes = 0
    
    private var startTime: Long = 0
    private var currentDuration: Long = 0

    private lateinit var sharedPreferences: SharedPreferences

    companion object {
        private const val PREFS_NAME = "SleepTrackerPrefs"
        private const val KEY_TOTAL_DURATION = "total_duration"
        private const val KEY_SESSION_COUNT = "session_count"
        private const val KEY_GOAL_HOUR = "goal_hour"
        private const val KEY_GOAL_MINUTE = "goal_minute"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        chronometer = findViewById(R.id.chronometer)
        btnStart = findViewById(R.id.btnStart)
        btnStop = findViewById(R.id.btnStop)
        btnReset = findViewById(R.id.btnReset)
        btnSettings = findViewById(R.id.btnSettings)
        tvSleepStage = findViewById(R.id.tvSleepStage)
        tvSummary = findViewById(R.id.tvSummary)
        tvGoalStatus = findViewById(R.id.tvGoalStatus)
        tvSleepEmoji = findViewById(R.id.tvSleepEmoji)

        loadData()

        btnStart.setOnClickListener { startTracking() }
        btnStop.setOnClickListener { stopTracking() }
        btnReset.setOnClickListener { resetTracking() }
        btnSettings.setOnClickListener { showGoalPicker() }

        chronometer.onChronometerTickListener = Chronometer.OnChronometerTickListener {
            updateSleepStage()
        }
    }

    private fun startTracking() {
        if (!isTracking) {
            startTime = System.currentTimeMillis()
            chronometer.base = SystemClock.elapsedRealtime()
            chronometer.start()
            isTracking = true
            btnStart.isEnabled = false
            btnStop.isEnabled = true
            tvSleepStage.text = getString(R.string.falling_asleep)
            tvSleepEmoji.text = "🥱" // Yawning face when starting
        }
    }

    private fun stopTracking() {
        if (isTracking) {
            chronometer.stop()
            currentDuration = System.currentTimeMillis() - startTime
            saveSession(currentDuration)

            isTracking = false
            btnStart.isEnabled = true
            btnStop.isEnabled = false
            tvSleepStage.text = getString(R.string.tracking_stopped)
            tvSleepEmoji.text = "✅" // Check mark when stopped

            showGoalFeedback(currentDuration)
        }
    }

    private fun resetTracking() {
        chronometer.stop()
        chronometer.base = SystemClock.elapsedRealtime()
        currentDuration = 0
        startTime = 0
        
        isTracking = false
        btnStart.isEnabled = true
        btnStop.isEnabled = false
        tvSleepStage.text = getString(R.string.not_tracking)
        tvSleepEmoji.text = "💤" // Default emoji
    }

    private fun updateSleepStage() {
        val elapsedMillis = SystemClock.elapsedRealtime() - chronometer.base
        val seconds = elapsedMillis / 1000

        when {
            seconds <= 20 -> {
                tvSleepStage.text = getString(R.string.falling_asleep)
                tvSleepEmoji.text = "😴"
            }
            seconds <= 40 -> {
                tvSleepStage.text = getString(R.string.light_sleep)
                tvSleepEmoji.text = "🛌"
            }
            else -> {
                tvSleepStage.text = getString(R.string.deep_sleep)
                tvSleepEmoji.text = "🌌"
            }
        }
    }

    private fun showGoalPicker() {
        TimePickerDialog(this, { _, h, m ->
            if (h == 0 && m == 0) {
                Toast.makeText(this, getString(R.string.invalid_goal), Toast.LENGTH_SHORT).show()
                return@TimePickerDialog
            }
            goalHours = h
            goalMinutes = m
            saveGoal(h, m)
            updateGoalUI()
        }, goalHours, goalMinutes, true).show()
    }

    private fun saveGoal(hour: Int, minute: Int) {
        sharedPreferences.edit().apply {
            putInt(KEY_GOAL_HOUR, hour)
            putInt(KEY_GOAL_MINUTE, minute)
            apply()
        }
    }

    private fun updateGoalUI() {
        tvGoalStatus.text = getString(R.string.goal_duration_format, goalHours, goalMinutes)
    }

    private fun saveSession(durationMillis: Long) {
        val totalDuration = sharedPreferences.getLong(KEY_TOTAL_DURATION, 0) + durationMillis
        val sessionCount = sharedPreferences.getInt(KEY_SESSION_COUNT, 0) + 1

        sharedPreferences.edit().apply {
            putLong(KEY_TOTAL_DURATION, totalDuration)
            putInt(KEY_SESSION_COUNT, sessionCount)
            apply()
        }

        updateSummaryUI(totalDuration, sessionCount)
    }

    private fun loadData() {
        val totalDuration = sharedPreferences.getLong(KEY_TOTAL_DURATION, 0)
        val sessionCount = sharedPreferences.getInt(KEY_SESSION_COUNT, 0)
        goalHours = sharedPreferences.getInt(KEY_GOAL_HOUR, 8)
        goalMinutes = sharedPreferences.getInt(KEY_GOAL_MINUTE, 0)

        updateSummaryUI(totalDuration, sessionCount)
        updateGoalUI()
    }

    private fun updateSummaryUI(totalDuration: Long, sessionCount: Int) {
        if (sessionCount == 0) {
            tvSummary.text = getString(R.string.avg_sleep_empty)
            return
        }

        val avgMillis = totalDuration / sessionCount
        val hours = avgMillis / 1000 / 3600
        val minutes = (avgMillis / 1000 / 60) % 60

        tvSummary.text = getString(R.string.avg_sleep_format, hours, minutes, sessionCount)
    }

    private fun showGoalFeedback(actualDurationMillis: Long) {
        val goalMillis = (goalHours * 3600 + goalMinutes * 60) * 1000L
        val diff = actualDurationMillis - goalMillis
        
        val diffMinTotal = Math.abs(diff) / 1000 / 60
        val h = diffMinTotal / 60
        val m = diffMinTotal % 60

        val message = if (diff < 0) {
            getString(R.string.less_than_goal, h, m)
        } else {
            getString(R.string.more_than_goal, h, m)
        }
        
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
