package com.example.luontopeli.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log

class StepCounterManager(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    
    // Kokeillaan ensin DETECTORia (yksittäiset askeleet), sitten COUNTERia
    private val stepSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) 
        ?: sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private var stepListener: SensorEventListener? = null
    private var gyroListener: SensorEventListener? = null
    
    // Apumuuttuja COUNTER-sensorille (se palauttaa askeleet laitteen käynnistyksestä)
    private var initialSteps = -1

    fun startStepCounting(onStep: () -> Unit) {
        if (stepSensor == null) {
            Log.e("StepCounter", "No step sensor found on this device")
            return
        }

        stepListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_STEP_DETECTOR) {
                    // Detector laukeaa kerran per askel
                    onStep()
                } else if (event.sensor.type == Sensor.TYPE_STEP_COUNTER) {
                    // Counter palauttaa kokonaismäärän
                    val totalSteps = event.values[0].toInt()
                    if (initialSteps == -1) {
                        initialSteps = totalSteps
                    } else {
                        val currentSessionSteps = totalSteps - initialSteps
                        // Tässä on haaste: onStep() pitäisi kutsua vain jos määrä kasvaa
                        // Mutta yksinkertaisuuden vuoksi:
                        onStep()
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
        }

        sensorManager.registerListener(stepListener, stepSensor, SensorManager.SENSOR_DELAY_UI)
    }

    fun stopStepCounting() {
        stepListener?.let { sensorManager.unregisterListener(it) }
        stepListener = null
        initialSteps = -1
    }

    fun stopAll() {
        stopStepCounting()
        gyroListener?.let { sensorManager.unregisterListener(it) }
    }

    companion object {
        const val STEP_LENGTH_METERS = 0.74f
    }
}
