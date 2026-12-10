package me.blog.korn123.easydiary.helper

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Shake detection built on the platform accelerometer, for the "shake to open quick settings" easter egg.
 *
 * This replaces `com.squareup:seismic` 1.0.3, which Square archived and left without a successor. The shake
 * criterion is the one seismic used, so the setting keeps behaving the same: a sample counts as *accelerating* when
 * the magnitude of the acceleration vector exceeds the threshold below, and the device counts as shaken when more
 * than three quarters of the samples from the last 0.5 s are accelerating while that window already spans at least
 * 0.25 s. The three-quarter rule is what keeps a single knock, a bump or a drop from opening the screen.
 */
class ShakeDetector(private val listener: Listener) : SensorEventListener {

    /**
     * How hard the device has to be shaken. [accelerationThreshold] is the magnitude in m/s² that one sample has to
     * exceed; gravity alone is about 9.8 m/s², so every step of sensitivity sits just above resting acceleration.
     */
    enum class Sensitivity(val accelerationThreshold: Int) {
        /** Lightest shake. */
        LIGHT(11),

        /** A normal shake. */
        MEDIUM(13),

        /** Deliberate shake. */
        HARD(15),
    }

    fun interface Listener {
        /**
         * Called on the thread that registered this detector, which is the main thread for the app's activities,
         * because [start] is called from their lifecycle callbacks.
         */
        fun hearShake()
    }

    var sensitivity: Sensitivity = Sensitivity.MEDIUM

    private val samples = AccelerationSampleBuffer()
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null

    /**
     * Starts listening for shakes.
     *
     * @param sensorDelay one of the `SensorManager.SENSOR_DELAY_*` values.
     * @return true when an accelerometer is listening, false when the device has none (nothing is registered then).
     */
    fun start(sensorManager: SensorManager, sensorDelay: Int = SensorManager.SENSOR_DELAY_FASTEST): Boolean {
        if (accelerometer != null) return true

        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return false
        this.sensorManager = sensorManager
        this.accelerometer = accelerometer
        sensorManager.registerListener(this, accelerometer, sensorDelay)
        return true
    }

    /** Stops listening. Safe to call when already stopped. */
    fun stop() {
        val accelerometer = accelerometer ?: return
        samples.clear()
        sensorManager?.unregisterListener(this, accelerometer)
        sensorManager = null
        this.accelerometer = null
    }

    override fun onSensorChanged(event: SensorEvent) {
        val accelerating = isAccelerating(event.values[0], event.values[1], event.values[2], sensitivity.accelerationThreshold)
        samples.add(event.timestamp, accelerating)
        if (samples.isShaking()) {
            samples.clear()
            listener.hearShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

/**
 * Sliding window of accelerometer samples that decides when the device is shaking.
 *
 * It holds no Android type, so the decision can be unit tested on the JVM; [ShakeDetector] only feeds it samples.
 */
internal class AccelerationSampleBuffer {
    private class Sample(val timestamp: Long, val accelerating: Boolean)

    private val samples = ArrayDeque<Sample>()
    private var acceleratingCount = 0

    /** Number of samples currently in the window. */
    val size: Int get() = samples.size

    /** Number of samples currently in the window that count as accelerating. */
    val acceleratingSamples: Int get() = acceleratingCount

    /** Adds a sample, first dropping the ones that fell out of the window. [timestamp] is in nanoseconds. */
    fun add(timestamp: Long, accelerating: Boolean) {
        purge(timestamp - MAX_WINDOW_SIZE_NANOS)
        samples.addLast(Sample(timestamp, accelerating))
        if (accelerating) acceleratingCount++
    }

    fun clear() {
        samples.clear()
        acceleratingCount = 0
    }

    /**
     * True when the window already spans [MIN_WINDOW_SIZE_NANOS] and more than three quarters of its samples are
     * accelerating.
     */
    fun isShaking(): Boolean {
        val oldest = samples.firstOrNull() ?: return false
        val newest = samples.last()
        return newest.timestamp - oldest.timestamp >= MIN_WINDOW_SIZE_NANOS &&
            acceleratingCount >= (samples.size shr 1) + (samples.size shr 2)
    }

    private fun purge(cutoff: Long) {
        // The newest MIN_QUEUE_SIZE samples are kept whatever their age, so a device that reports events sparsely can
        // still fill the window.
        while (samples.size >= MIN_QUEUE_SIZE && cutoff - samples.first().timestamp > 0) {
            if (samples.removeFirst().accelerating) acceleratingCount--
        }
    }

    companion object {
        /** Window length in nanoseconds: 0.5 s. */
        const val MAX_WINDOW_SIZE_NANOS = 500_000_000L

        /** Shortest span the window must cover before it may report a shake: 0.25 s. */
        const val MIN_WINDOW_SIZE_NANOS = MAX_WINDOW_SIZE_NANOS / 2

        /** Samples kept regardless of their age. */
        const val MIN_QUEUE_SIZE = 4
    }
}

/**
 * True when the magnitude of the acceleration vector exceeds [threshold] m/s². Squared values are compared to skip
 * the square root, which is what the removed library did as well.
 */
internal fun isAccelerating(ax: Float, ay: Float, az: Float, threshold: Int): Boolean {
    val magnitudeSquared = ax.toDouble() * ax + ay.toDouble() * ay + az.toDouble() * az
    return magnitudeSquared > threshold.toDouble() * threshold
}
