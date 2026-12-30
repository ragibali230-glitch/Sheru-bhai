package com.example.engine

import android.opengl.Matrix
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.sqrt

object Math3D {
    const val DEG_TO_RAD = (PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / PI).toFloat()

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun damp(a: Float, b: Float, lambda: Float, dt: Float): Float =
        lerp(a, b, 1f - exp(-lambda * dt))

    fun clamp(v: Float, lo: Float, hi: Float): Float =
        if (v < lo) lo else if (v > hi) hi else v

    fun normalizeAngleDeg(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    fun dampAngleDeg(current: Float, target: Float, lambda: Float, dt: Float): Float {
        val diff = normalizeAngleDeg(target - current)
        return current + diff * (1f - exp(-lambda * dt))
    }

    fun distXZ(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = ax - bx
        val dz = az - bz
        return sqrt(dx * dx + dz * dz)
    }

    fun setTransform(
        out: FloatArray,
        tx: Float,
        ty: Float,
        tz: Float,
        rx: Float = 0f,
        ry: Float = 0f,
        rz: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f,
    ) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, tx, ty, tz)
        if (ry != 0f) Matrix.rotateM(out, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(out, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(out, 0, rz, 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(out, 0, sx, sy, sz)
    }

    fun sinD(deg: Float): Float = sin(deg * DEG_TO_RAD)
    fun cosD(deg: Float): Float = cos(deg * DEG_TO_RAD)

    fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp((x - edge0) / (edge1 - edge0), 0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun absF(v: Float): Float = abs(v)
}
