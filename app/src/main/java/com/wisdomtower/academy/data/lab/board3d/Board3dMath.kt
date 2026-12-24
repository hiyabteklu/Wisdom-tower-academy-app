package com.wisdomtower.academy.data.lab.board3d

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure Kotlin 3D perspective camera projection & ray-plane hit testing for the breadboard.
 * World coordinates: X right, Y down on board, Z up out of board (in grid cell units).
 * Zero allocations on projection hot path.
 */
data class BoardCamera(
    val yawDeg: Float = -24f,
    val pitchDeg: Float = 52f, // 20..90 deg (90 = flat top editing view)
    val distance: Float = 26f,
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    val fovDeg: Float = 44f
) {
    fun clamped(): BoardCamera = copy(
        pitchDeg = pitchDeg.coerceIn(20f, 90f),
        distance = distance.coerceIn(7f, 68f)
    )

    companion object {
        val TOP = BoardCamera(yawDeg = 0f, pitchDeg = 90f, distance = 22f)
        val ISO_3D = BoardCamera(yawDeg = -28f, pitchDeg = 46f, distance = 25f)
        val LEFT = BoardCamera(yawDeg = -55f, pitchDeg = 40f, distance = 25f)
        val RIGHT = BoardCamera(yawDeg = 55f, pitchDeg = 40f, distance = 25f)
        val RESET = ISO_3D
    }
}

class BoardProjector {
    var screenW: Float = 1f
    var screenH: Float = 1f
    private var focal = 1f

    // Precomputed basis vectors (camera right, up, forward) & camera origin
    private var camX = 0f; private var camY = 0f; private var camZ = 0f
    private var rX = 1f; private var rY = 0f; private var rZ = 0f
    private var uX = 0f; private var uY = -1f; private var uZ = 0f
    private var fX = 0f; private var fY = 0f; private var fZ = -1f

    fun update(camera: BoardCamera, widthPx: Float, heightPx: Float) {
        screenW = widthPx.coerceAtLeast(1f)
        screenH = heightPx.coerceAtLeast(1f)
        val c = camera.clamped()
        val fovRad = Math.toRadians(c.fovDeg.toDouble()).toFloat()
        focal = (minOf(screenW, screenH) * 0.5f) / tan(fovRad * 0.5f).coerceAtLeast(0.1f)

        val yaw = Math.toRadians(c.yawDeg.toDouble()).toFloat()
        val pitch = Math.toRadians(c.pitchDeg.toDouble()).toFloat()
        val cosP = cos(pitch)
        val sinP = sin(pitch)
        val sinY = sin(yaw)
        val cosY = cos(yaw)

        // Camera sits at spherical offset around (targetX, targetY, 0)
        camX = c.targetX + c.distance * cosP * sinY
        camY = c.targetY + c.distance * cosP * cosY
        camZ = c.distance * sinP

        // Forward points from camera toward target
        fX = -cosP * sinY
        fY = -cosP * cosY
        fZ = -sinP

        // Right vector = normalize(forward x worldUp(0,0,1)) -> (cosY, -sinY, 0)
        rX = cosY
        rY = -sinY
        rZ = 0f

        // Up vector = right x forward (keeps screen Y pointing downward when negated)
        uX = rY * fZ - rZ * fY
        uY = rZ * fX - rX * fZ
        uZ = rX * fY - rY * fX
    }

    /** Project world (wx, wy, wz) into caller-provided 2-float screen array (sx, sy). Returns depth > 0 if visible. */
    fun project(wx: Float, wy: Float, wz: Float, outXY: FloatArray): Float {
        val dx = wx - camX
        val dy = wy - camY
        val dz = wz - camZ
        val depth = dx * fX + dy * fY + dz * fZ
        if (depth <= 0.1f) return -1f
        val xCam = dx * rX + dy * rY + dz * rZ
        val yCam = dx * uX + dy * uY + dz * uZ
        val scale = focal / depth
        outXY[0] = screenW * 0.5f + xCam * scale
        outXY[1] = screenH * 0.5f - yCam * scale
        return depth
    }

    /** Approximate pixel size of 1 world unit at (wx, wy, wz). */
    fun scaleAt(wx: Float, wy: Float, wz: Float): Float {
        val dx = wx - camX
        val dy = wy - camY
        val dz = wz - camZ
        val depth = (dx * fX + dy * fY + dz * fZ).coerceAtLeast(0.5f)
        return focal / depth
    }

    /** Intersect screen ray (sx, sy) with the board plane Z = planeZ. Returns false if parallel. */
    fun screenToBoardPlane(sx: Float, sy: Float, planeZ: Float, outXY: FloatArray): Boolean {
        val xn = (sx - screenW * 0.5f) / focal
        val yn = -(sy - screenH * 0.5f) / focal
        val dirX = fX + xn * rX + yn * uX
        val dirY = fY + xn * rY + yn * uY
        val dirZ = fZ + xn * rZ + yn * uZ
        if (kotlin.math.abs(dirZ) < 1e-4f) return false
        val t = (planeZ - camZ) / dirZ
        if (t <= 0f) return false
        outXY[0] = camX + dirX * t
        outXY[1] = camY + dirY * t
        return true
    }
}
