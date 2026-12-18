package com.example.ui.gameengine

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.*

enum class TimerState {
    IDLE,
    PREPARING,
    RUNNING,
    PAUSED,
    FINISHED
}

object ChallengeTimerEngine {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var timerJob: Job? = null

    private val _remainingSeconds = mutableIntStateOf(45)
    val remainingSeconds: State<Int> = _remainingSeconds

    private val _totalSeconds = mutableIntStateOf(45)
    val totalSeconds: State<Int> = _totalSeconds

    private val _state = mutableStateOf(TimerState.IDLE)
    val state: State<TimerState> = _state

    private var onFinishedCallback: (() -> Unit)? = null

    fun parseDurationFromText(text: String, defaultSeconds: Int = 45): Int {
        return parseChallengeDurationSeconds(text, defaultSeconds)
    }

    fun prepare(durationSeconds: Int, onFinished: (() -> Unit)? = null) {
        timerJob?.cancel()
        _totalSeconds.intValue = durationSeconds
        _remainingSeconds.intValue = durationSeconds
        _state.value = TimerState.PREPARING
        onFinishedCallback = onFinished
    }

    fun start(durationSeconds: Int, onFinished: (() -> Unit)? = null) {
        prepare(durationSeconds, onFinished)
        startNow()
    }

    fun startNow() {
        if (_state.value == TimerState.PREPARING || _state.value == TimerState.PAUSED) {
            _state.value = TimerState.RUNNING
            timerJob?.cancel()
            timerJob = scope.launch {
                while (_remainingSeconds.intValue > 0 && _state.value == TimerState.RUNNING) {
                    delay(1000)
                    if (!SessionConstitution.isPaused && _state.value == TimerState.RUNNING) {
                        _remainingSeconds.intValue -= 1
                    }
                }
                if (_remainingSeconds.intValue == 0 && _state.value == TimerState.RUNNING) {
                    _state.value = TimerState.FINISHED
                    onFinishedCallback?.invoke()
                }
            }
        }
    }

    fun pause() {
        if (_state.value == TimerState.RUNNING) {
            _state.value = TimerState.PAUSED
        }
    }

    fun resume() {
        if (_state.value == TimerState.PAUSED) {
            startNow()
        }
    }

    fun reset() {
        _remainingSeconds.intValue = _totalSeconds.intValue
        _state.value = TimerState.PREPARING
        timerJob?.cancel()
    }

    fun stop() {
        timerJob?.cancel()
        _state.value = TimerState.IDLE
    }
}
