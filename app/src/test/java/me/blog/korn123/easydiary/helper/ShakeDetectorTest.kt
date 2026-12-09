package me.blog.korn123.easydiary.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the accelerometer shake detection that replaced `com.squareup:seismic` (issue #359, Phase 3.2).
 *
 * [AccelerationSampleBuffer] and [isAccelerating] hold no Android type, so the whole decision - threshold, window
 * length and the three-quarter rule - is verified here on the JVM. [ShakeDetector] itself only registers the sensor
 * and forwards its samples.
 */
class ShakeDetectorTest {
    private val millisInNanos = 1_000_000L
    private val light = ShakeDetector.Sensitivity.LIGHT.accelerationThreshold
    private val medium = ShakeDetector.Sensitivity.MEDIUM.accelerationThreshold
    private val hard = ShakeDetector.Sensitivity.HARD.accelerationThreshold

    /***************************************************************************************************
     *   acceleration threshold
     ***************************************************************************************************/
    @Test
    fun `gravity alone is below every sensitivity threshold`() {
        assertFalse(isAccelerating(0f, 0f, 9.81f, light))
        assertFalse(isAccelerating(0f, 0f, 9.81f, medium))
        assertFalse(isAccelerating(0f, 0f, 9.81f, hard))
    }

    @Test
    fun `a sample has to exceed the threshold`() {
        assertFalse(isAccelerating(light.toFloat(), 0f, 0f, light))
        assertTrue(isAccelerating(light + 0.01f, 0f, 0f, light))
        assertFalse(isAccelerating(hard.toFloat(), 0f, 0f, hard))
        assertTrue(isAccelerating(hard + 0.01f, 0f, 0f, hard))
    }

    @Test
    fun `the threshold applies to the magnitude of all three axes`() {
        // sqrt(7^2 + 7^2 + 7^2) = 12.12 m/s^2.
        assertTrue(isAccelerating(7f, 7f, 7f, light))
        assertFalse(isAccelerating(7f, 7f, 7f, medium))
        // sqrt(5^2 + 5^2 + 5^2) = 8.66 m/s^2, still below gravity.
        assertFalse(isAccelerating(5f, 5f, 5f, light))
    }

    @Test
    fun `the lighter the sensitivity the easier a sample counts`() {
        val sample = floatArrayOf(12f, 0f, 0f)
        assertTrue(isAccelerating(sample[0], sample[1], sample[2], light))
        assertFalse(isAccelerating(sample[0], sample[1], sample[2], medium))
        assertFalse(isAccelerating(sample[0], sample[1], sample[2], hard))
    }

    /***************************************************************************************************
     *   shake window
     ***************************************************************************************************/
    @Test
    fun `a window shorter than a quarter second never reports a shake`() {
        val buffer = AccelerationSampleBuffer()
        repeat(24) { index -> buffer.add(index * 10 * millisInNanos, true) }

        assertEquals(24, buffer.size)
        assertEquals(24, buffer.acceleratingSamples)
        assertFalse(buffer.isShaking())
    }

    @Test
    fun `a sustained shake spanning a quarter second reports a shake`() {
        val buffer = AccelerationSampleBuffer()
        repeat(26) { index -> buffer.add(index * 10 * millisInNanos, true) }

        assertTrue(buffer.isShaking())
    }

    @Test
    fun `an empty buffer is not shaking`() {
        assertFalse(AccelerationSampleBuffer().isShaking())
    }

    @Test
    fun `clearing the buffer forgets the shake`() {
        val buffer = AccelerationSampleBuffer()
        repeat(30) { index -> buffer.add(index * 10 * millisInNanos, true) }
        assertTrue(buffer.isShaking())

        buffer.clear()

        assertEquals(0, buffer.size)
        assertEquals(0, buffer.acceleratingSamples)
        assertFalse(buffer.isShaking())
    }

    @Test
    fun `an isolated spike among quiet samples is not a shake`() {
        val buffer = AccelerationSampleBuffer()
        buffer.add(0, true)
        repeat(40) { index -> buffer.add((index + 1) * 10 * millisInNanos, false) }
        buffer.add(500 * millisInNanos, true)

        assertFalse(buffer.isShaking())
    }

    @Test
    fun `half the samples accelerating is below the three quarter rule`() {
        val buffer = AccelerationSampleBuffer()
        repeat(30) { index -> buffer.add(index * 10 * millisInNanos, index % 2 == 0) }

        assertEquals(15, buffer.acceleratingSamples)
        assertFalse(buffer.isShaking())
    }

    @Test
    fun `samples that leave the half second window stop counting`() {
        val buffer = AccelerationSampleBuffer()
        // 0.5 s of shaking at one sample per 10 ms.
        repeat(50) { index -> buffer.add(index * 10 * millisInNanos, true) }
        assertTrue(buffer.isShaking())

        // Then 0.6 s at rest: every accelerating sample leaves the window and only quiet ones remain.
        repeat(60) { index -> buffer.add((50 + index) * 10 * millisInNanos, false) }

        assertEquals(0, buffer.acceleratingSamples)
        assertFalse(buffer.isShaking())
    }

    @Test
    fun `the newest four samples are kept whatever their age`() {
        val buffer = AccelerationSampleBuffer()
        repeat(10) { index -> buffer.add(index * 500 * millisInNanos, false) }

        assertEquals(AccelerationSampleBuffer.MIN_QUEUE_SIZE, buffer.size)
        assertFalse(buffer.isShaking())
    }

    @Test
    fun `the window length and the minimum queue size are the ones the removed library used`() {
        assertEquals(500 * millisInNanos, AccelerationSampleBuffer.MAX_WINDOW_SIZE_NANOS)
        assertEquals(250 * millisInNanos, AccelerationSampleBuffer.MIN_WINDOW_SIZE_NANOS)
        assertEquals(4, AccelerationSampleBuffer.MIN_QUEUE_SIZE)
    }
}
