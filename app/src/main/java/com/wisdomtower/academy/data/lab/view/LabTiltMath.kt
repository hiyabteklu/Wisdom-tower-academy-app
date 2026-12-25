package com.wisdomtower.academy.data.lab.view

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Pure Kotlin 2.5D tilt & spin camera math matching `docs/VIRTUAL_LAB_NEXT.md` §B:
 *  - Default is flat top view (tiltX=0, tiltY=0, spin=0).
 *  - Splits 1-finger empty-board swipe around screen centre into:
 *      tangential (around centre) = spin
 *      radial (toward/away from centre) = tilt
 *  - Within 15% of centre half-dimension: tilt only, so spin never jumps.
 *  - Limits: tilt <= 30 deg, spin <= 45 deg. Soft stop at limits, snap to flat within 4 deg.
 *  - Exact inverse ray-plane projection so taps and drags hit the right dot when tilted.
 */
data class LabTiltState(
    val enabled: Boolean = false,
    val tiltXDeg: Float = 0f, // pitch up/down (-30..30)
    val tiltYDeg: Float = 0f, // roll left/right (-30..30)
    val spinDeg: Float = 0f   // yaw around board normal (-45..45)
) {
    val isFlat: Boolean
        get() = abs(tiltXDeg) < 0.01f && abs(tiltYDeg) < 0.01f && abs(spinDeg) < 0.01f
}

data class Vec2(val x: Float, val y: Float)

object LabTiltMath {
    const val MAX_TILT_DEG = 30f
    const val MAX_SPIN_DEG = 45f
    const val SNAP_FLAT_DEG = 4f
    const val CENTER_DEADZONE_FRAC = 0.15f
    const val FOCAL_DISTANCE = 1500f

    private const val DEG2RAD = (PI / 180.0).toFloat()

    /**
     * Applies one screen-space drag increment ([dx], [dy]) at pointer ([px], [py])
     * around viewport center ([centerX], [centerY]) with half-size [refRadius].
     */
    fun applyOrbitDrag(
        state: LabTiltState,
        px: Float,
        py: Float,
        dx: Float,
        dy: Float,
        centerX: Float,
        centerY: Float,
        refRadius: Float
    ): LabTiltState {
        val rx = px - centerX
        val ry = py - centerY
        val dist = hypot(rx, ry)
        val deadzone = refRadius * CENTER_DEADZONE_FRAC

        val sensitivityTilt = 0.14f
        val sensitivitySpin = 0.18f

        var nextTiltX = state.tiltXDeg
        var nextTiltY = state.tiltYDeg
        var nextSpin = state.spinDeg

        if (dist <= deadzone) {
            // Inside 15% deadzone: tilt only, spin never jumps.
            nextTiltX = softClamp(nextTiltX - dy * sensitivityTilt, MAX_TILT_DEG)
            nextTiltY = softClamp(nextTiltY + dx * sensitivityTilt, MAX_TILT_DEG)
        } else {
            val ux = rx / dist
            val uy = ry / dist
            // Radial unit vector points away from center; tangential unit vector points clockwise on screen (y down).
            val tx = -uy
            val ty = ux

            val radial = dx * ux + dy * uy
            val tangential = dx * tx + dy * ty

            // Bottom-left swipe up -> tx>0, ty<0 -> tangential > 0 -> clockwise (+) spin
            // Bottom-right swipe up -> tx>0, ty>0 -> tangential < 0 -> counter-clockwise (-) spin
            nextSpin = softClamp(nextSpin + tangential * sensitivitySpin, MAX_SPIN_DEG)

            // Radial pull projects onto tilt axes aligned with where the finger sits on screen
            nextTiltX = softClamp(nextTiltX - radial * uy * sensitivityTilt, MAX_TILT_DEG)
            nextTiltY = softClamp(nextTiltY + radial * ux * sensitivityTilt, MAX_TILT_DEG)
        }

        return state.copy(
            tiltXDeg = nextTiltX.coerceIn(-MAX_TILT_DEG, MAX_TILT_DEG),
            tiltYDeg = nextTiltY.coerceIn(-MAX_TILT_DEG, MAX_TILT_DEG),
            spinDeg = nextSpin.coerceIn(-MAX_SPIN_DEG, MAX_SPIN_DEG)
        )
    }

    /** Softly resists approaching the limit. */
    private fun softClamp(value: Float, limit: Float): Float {
        if (abs(value) <= limit * 0.85f) return value
        val sign = if (value >= 0f) 1f else -1f
        val excess = abs(value) - limit * 0.85f
        val damped = limit * 0.85f + excess * (1f / (1f + excess / (limit * 0.15f)))
        return (sign * damped).coerceIn(-limit, limit)
    }

    /** Snaps angles back to exactly 0 if within [SNAP_FLAT_DEG] of flat. */
    fun snapFlatIfNear(state: LabTiltState): LabTiltState {
        return state.copy(
            tiltXDeg = if (abs(state.tiltXDeg) <= SNAP_FLAT_DEG) 0f else state.tiltXDeg,
            tiltYDeg = if (abs(state.tiltYDeg) <= SNAP_FLAT_DEG) 0f else state.tiltYDeg,
            spinDeg = if (abs(state.spinDeg) <= SNAP_FLAT_DEG) 0f else state.spinDeg
        )
    }

    /** Returns exact flat top-down view. */
    fun flat(enabled: Boolean = false): LabTiltState = LabTiltState(enabled = enabled)

    /** Rotation matrix rows (R = R_x * R_y * R_z) applied to plane point (x, y, 0). */
    private fun basis(state: LabTiltState): FloatArray {
        val ax = state.tiltXDeg * DEG2RAD
        val ay = state.tiltYDeg * DEG2RAD
        val az = state.spinDeg * DEG2RAD
        val cx = cos(ax); val sx = sin(ax)
        val cy = cos(ay); val sy = sin(ay)
        val cz = cos(az); val sz = sin(az)

        // R = Rx * Ry * Rz
        // First two columns (applied to x, y on z=0 plane) and 3rd column (plane normal)
        val r00 = cy * cz
        val r01 = -cy * sz
        val r10 = sx * sy * cz + cx * sz
        val r11 = -sx * sy * sz + cx * cz
        val r20 = -cx * sy * cz + sx * sz
        val r21 = cx * sy * sz + sx * cz
        return floatArrayOf(r00, r01, r10, r11, r20, r21)
    }

    /**
     * Projects a flat-canvas coordinate ([localX], [localY]) measured relative to screen center
     * through the 2.5D tilt/spin camera into screen coordinate relative to ([centerX], [centerY]).
     */
    fun project(
        localX: Float,
        localY: Float,
        state: LabTiltState,
        centerX: Float,
        centerY: Float
    ): Vec2 {
        if (state.isFlat) return Vec2(centerX + localX, centerY + localY)
        val m = basis(state)
        val x3 = m[0] * localX + m[1] * localY
        val y3 = m[2] * localX + m[3] * localY
        val z3 = m[4] * localX + m[5] * localY
        val denom = (FOCAL_DISTANCE + z3).coerceAtLeast(FOCAL_DISTANCE * 0.25f)
        val scale = FOCAL_DISTANCE / denom
        return Vec2(centerX + x3 * scale, centerY + y3 * scale)
    }

    /**
     * Exact inverse perspective projection: maps a screen tap ([screenX], [screenY]) back onto
     * the tilted board plane coordinate (relative to screen center).
     */
    fun unproject(
        screenX: Float,
        screenY: Float,
        state: LabTiltState,
        centerX: Float,
        centerY: Float
    ): Vec2 {
        val sx = screenX - centerX
        val sy = screenY - centerY
        if (state.isFlat) return Vec2(sx, sy)

        val m = basis(state)
        // Solve 2x2 linear system derived from:
        //   x3 = sx * (F + z3) / F  =>  (m00 - (sx/F)*m20)*x + (m01 - (sx/F)*m21)*y = sx
        //   y3 = sy * (F + z3) / F  =>  (m10 - (sy/F)*m20)*x + (m11 - (sy/F)*m21)*y = sy
        val ux = sx / FOCAL_DISTANCE
        val uy = sy / FOCAL_DISTANCE

        val a = m[0] - ux * m[4]
        val b = m[1] - ux * m[5]
        val c = m[2] - uy * m[4]
        val d = m[3] - uy * m[5]

        val det = a * d - b * c
        if (abs(det) < 1e-6f) return Vec2(sx, sy)
        val invDet = 1f / det
        val lx = (d * sx - b * sy) * invDet
        val ly = (-c * sx + a * sy) * invDet
        return Vec2(lx, ly)
    }
}
