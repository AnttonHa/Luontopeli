package com.example.luontopeli.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.luontopeli.data.local.AppDatabase
import com.example.luontopeli.data.local.entity.WalkSession
import com.example.luontopeli.sensor.StepCounterManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WalkViewModel(application: Application) : AndroidViewModel(application) {

    private val stepManager = StepCounterManager(application)
    private val db = AppDatabase.getDatabase(application)

    private val _currentSession = MutableStateFlow<WalkSession?>(null)
    val currentSession: StateFlow<WalkSession?> = _currentSession.asStateFlow()

    private val _isWalking = MutableStateFlow(false)
    val isWalking: StateFlow<Boolean> = _isWalking.asStateFlow()

    // Erillinen tila sekunneille, jotta UI päivittyy takuulla sekunnin välein
    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private var timerJob: Job? = null

    fun startWalk() {
        if (_isWalking.value) return

        val session = WalkSession(startTime = System.currentTimeMillis())
        _currentSession.value = session
        _isWalking.value = true
        _elapsedSeconds.value = 0L

        startTimer()

        stepManager.startStepCounting {
            _currentSession.update { current ->
                current?.copy(
                    stepCount = current.stepCount + 1,
                    distanceMeters = (current.stepCount + 1) * StepCounterManager.STEP_LENGTH_METERS
                )
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            while (_isWalking.value) {
                delay(1000)
                _elapsedSeconds.value = (System.currentTimeMillis() - startTime) / 1000
            }
        }
    }

    fun stopWalk() {
        timerJob?.cancel()
        stepManager.stopStepCounting()
        _isWalking.value = false

        val finalSession = _currentSession.value?.copy(
            endTime = System.currentTimeMillis(),
            isActive = false
        )
        _currentSession.value = finalSession

        viewModelScope.launch {
            finalSession?.let { db.walkSessionDao().insert(it) }
        }
    }

    /**
     * Testitoiminto emulaattoria varten: lisää askeleita manuaalisesti.
     */
    fun addTestSteps() {
        if (_isWalking.value) {
            _currentSession.update { current ->
                val newSteps = (current?.stepCount ?: 0) + 10
                current?.copy(
                    stepCount = newSteps,
                    distanceMeters = newSteps * StepCounterManager.STEP_LENGTH_METERS
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        stepManager.stopAll()
    }
}

fun formatDistance(meters: Float): String {
    return if (meters < 1000f) "${meters.toInt()} m"
    else "${"%.2f".format(meters / 1000f)} km"
}

fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s)
    else "%02d:%02d".format(m, s)
}
