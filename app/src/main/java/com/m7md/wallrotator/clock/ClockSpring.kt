package com.m7md.wallrotator.clock

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/** Damped spring used to move / shrink the clock when notifications arrive. */
class ClockSpring(initial: Float, private val stiffness: Float, dampingRatio: Float) {
    private val damping = 2f * dampingRatio * sqrt(stiffness)

    var value: Float = initial
        private set
    private var velocity = 0f
    var target: Float = initial

    val settled: Boolean
        get() = abs(value - target) < 0.001f && abs(velocity) < 0.002f

    /** Returns true while still moving. */
    fun step(dtSeconds: Float): Boolean {
        if (settled) {
            value = target
            velocity = 0f
            return false
        }
        var remaining = dtSeconds.coerceIn(0f, 0.064f)
        while (remaining > 0f) {
            val h = min(remaining, 0.004f)
            val force = -stiffness * (value - target) - damping * velocity
            velocity += force * h
            value += velocity * h
            remaining -= h
        }
        if (settled) {
            value = target
            velocity = 0f
            return false
        }
        return true
    }

    fun snap() {
        value = target
        velocity = 0f
    }
}
