package com.example.engine

import android.opengl.GLES20
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Lightweight interleaved vertex buffer mesh (pos[3], normal[3], color[3] = 9 floats per vertex).
 */
class Mesh(val vertexData: FloatArray, val vertexCount: Int) {
    private val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertexData.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertexData)
            position(0)
        }

    fun draw(
        shader: ShaderProgram,
        model: FloatArray,
        vp: FloatArray,
        mvpScratch: FloatArray,
        tintR: Float = 1f,
        tintG: Float = 1f,
        tintB: Float = 1f,
        specPower: Float = 24f,
        specStrength: Float = 0.25f,
        emissive: Float = 0f,
        rimStrength: Float = 0.22f,
        alpha: Float = 1f,
    ) {
        Matrix.multiplyMM(mvpScratch, 0, vp, 0, model, 0)
        GLES20.glUniformMatrix4fv(shader.uMvp, 1, false, mvpScratch, 0)
        GLES20.glUniformMatrix4fv(shader.uModel, 1, false, model, 0)
        GLES20.glUniform3f(shader.uTint, tintR, tintG, tintB)
        GLES20.glUniform1f(shader.uSpecPower, specPower)
        GLES20.glUniform1f(shader.uSpecStrength, specStrength)
        GLES20.glUniform1f(shader.uEmissive, emissive)
        GLES20.glUniform1f(shader.uRimStrength, rimStrength)
        GLES20.glUniform1f(shader.uAlpha, alpha)

        val stride = 9 * 4
        buffer.position(0)
        GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(shader.aPosition)

        buffer.position(3)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(shader.aNormal)

        buffer.position(6)
        GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(shader.aColor)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

class MeshBuilder {
    private val data = ArrayList<Float>(1024)

    private fun pushV(px: Float, py: Float, pz: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
        data.add(px); data.add(py); data.add(pz)
        data.add(nx); data.add(ny); data.add(nz)
        data.add(r); data.add(g); data.add(b)
    }

    fun addTri(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        r: Float, g: Float, b: Float,
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x2 - x0; val vy = y2 - y0; val vz = z2 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        pushV(x0, y0, z0, nx, ny, nz, r, g, b)
        pushV(x1, y1, z1, nx, ny, nz, r, g, b)
        pushV(x2, y2, z2, nx, ny, nz, r, g, b)
    }

    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float,
    ) {
        addTri(x0, y0, z0, x1, y1, z1, x2, y2, z2, r, g, b)
        addTri(x0, y0, z0, x2, y2, z2, x3, y3, z3, r, g, b)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        // Front (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b)
        // Back (-Z)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b)
        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r, g, b)
    }

    fun addTaperedBox(
        cx: Float, cy: Float, cz: Float,
        bx: Float, bz: Float, tx: Float, tz: Float, h: Float,
        r: Float, g: Float, b: Float,
    ) {
        val hbx = bx * 0.5f; val hbz = bz * 0.5f
        val htx = tx * 0.5f; val htz = tz * 0.5f
        val y0 = cy - h * 0.5f; val y1 = cy + h * 0.5f
        addQuad(cx - hbx, y0, cz + hbz, cx + hbx, y0, cz + hbz, cx + htx, y1, cz + htz, cx - htx, y1, cz + htz, r, g, b)
        addQuad(cx + hbx, y0, cz - hbz, cx - hbx, y0, cz - hbz, cx - htx, y1, cz - htz, cx + htx, y1, cz - htz, r, g, b)
        addQuad(cx + hbx, y0, cz + hbz, cx + hbx, y0, cz - hbz, cx + htx, y1, cz - htz, cx + htx, y1, cz + htz, r, g, b)
        addQuad(cx - hbx, y0, cz - hbz, cx - hbx, y0, cz + hbz, cx - htx, y1, cz + htz, cx - htx, y1, cz - htz, r, g, b)
        addQuad(cx - htx, y1, cz + htz, cx + htx, y1, cz + htz, cx + htx, y1, cz - htz, cx - htx, y1, cz - htz, r, g, b)
        addQuad(cx - hbx, y0, cz - hbz, cx + hbx, y0, cz - hbz, cx + hbx, y0, cz + hbz, cx - hbx, y0, cz + hbz, r, g, b)
    }

    fun addCylinder(
        cx: Float, cy: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float,
        segments: Int,
        r: Float, g: Float, b: Float,
    ) {
        val y0 = cy - height * 0.5f
        val y1 = cy + height * 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val bx0 = cx + c0 * radiusBottom; val bz0 = cz + s0 * radiusBottom
            val bx1 = cx + c1 * radiusBottom; val bz1 = cz + s1 * radiusBottom
            val tx0 = cx + c0 * radiusTop; val tz0 = cz + s0 * radiusTop
            val tx1 = cx + c1 * radiusTop; val tz1 = cz + s1 * radiusTop
            addQuad(bx0, y0, bz0, bx1, y0, bz1, tx1, y1, tz1, tx0, y1, tz0, r, g, b)
            if (radiusTop > 0.001f) {
                addTri(cx, y1, cz, tx1, y1, tz1, tx0, y1, tz0, r, g, b)
            }
            if (radiusBottom > 0.001f) {
                addTri(cx, y0, cz, bx0, y0, bz0, bx1, y0, bz1, r, g, b)
            }
        }
    }

    fun addWheel(radius: Float, width: Float, segments: Int, tireR: Float, tireG: Float, tireB: Float, rimR: Float, rimG: Float, rimB: Float) {
        // Oriented along X axis (axle)
        val hx = width * 0.5f
        val rimRad = radius * 0.62f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val y0 = cos(a0) * radius; val z0 = sin(a0) * radius
            val y1 = cos(a1) * radius; val z1 = sin(a1) * radius
            // Tread
            addQuad(-hx, y0, z0, hx, y0, z0, hx, y1, z1, -hx, y1, z1, tireR, tireG, tireB)
            // Outer rim caps
            val ry0 = cos(a0) * rimRad; val rz0 = sin(a0) * rimRad
            val ry1 = cos(a1) * rimRad; val rz1 = sin(a1) * rimRad
            addTri(hx, 0f, 0f, hx, ry1, rz1, hx, ry0, rz0, rimR, rimG, rimB)
            addTri(-hx, 0f, 0f, -hx, ry0, rz0, -hx, ry1, rz1, rimR, rimG, rimB)
            // Tire sidewalls
            addQuad(hx, ry0, rz0, hx, ry1, rz1, hx, y1, z1, hx, y0, z0, tireR, tireG, tireB)
            addQuad(-hx, y0, z0, -hx, y1, z1, -hx, ry1, rz1, -hx, ry0, rz0, tireR, tireG, tireB)
        }
    }

    fun addEllipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        latSegs: Int, lonSegs: Int,
        r: Float, g: Float, b: Float,
    ) {
        for (i in 0 until latSegs) {
            val v0 = (-PI * 0.5 + PI * i / latSegs).toFloat()
            val v1 = (-PI * 0.5 + PI * (i + 1) / latSegs).toFloat()
            val cv0 = cos(v0); val sv0 = sin(v0)
            val cv1 = cos(v1); val sv1 = sin(v1)
            for (j in 0 until lonSegs) {
                val u0 = (2.0 * PI * j / lonSegs).toFloat()
                val u1 = (2.0 * PI * (j + 1) / lonSegs).toFloat()
                val cu0 = cos(u0); val su0 = sin(u0)
                val cu1 = cos(u1); val su1 = sin(u1)

                val p00x = cx + rx * cv0 * cu0; val p00y = cy + ry * sv0; val p00z = cz + rz * cv0 * su0
                val p01x = cx + rx * cv0 * cu1; val p01y = cy + ry * sv0; val p01z = cz + rz * cv0 * su1
                val p11x = cx + rx * cv1 * cu1; val p11y = cy + ry * sv1; val p11z = cz + rz * cv1 * su1
                val p10x = cx + rx * cv1 * cu0; val p10y = cy + ry * sv1; val p10z = cz + rz * cv1 * su0

                pushV(p00x, p00y, p00z, cv0 * cu0, sv0, cv0 * su0, r, g, b)
                pushV(p10x, p10y, p10z, cv1 * cu0, sv1, cv1 * su0, r, g, b)
                pushV(p11x, p11y, p11z, cv1 * cu1, sv1, cv1 * su1, r, g, b)

                pushV(p00x, p00y, p00z, cv0 * cu0, sv0, cv0 * su0, r, g, b)
                pushV(p11x, p11y, p11z, cv1 * cu1, sv1, cv1 * su1, r, g, b)
                pushV(p01x, p01y, p01z, cv0 * cu1, sv0, cv0 * su1, r, g, b)
            }
        }
    }

    /**
     * Sculpted tapered curved hair/fur lock for Sheru Bhai's voluminous layered white mane.
     */
    fun addManeLock(
        ox: Float, oy: Float, oz: Float,
        dirX: Float, dirY: Float, dirZ: Float,
        length: Float, baseWidth: Float, baseDepth: Float,
        droop: Float,
        r: Float, g: Float, b: Float,
    ) {
        val len = sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ).coerceAtLeast(1e-4f)
        val dx = dirX / len; val dy = dirY / len; val dz = dirZ / len
        // Side vector
        var sx = -dz; var sz = dx
        val slen = sqrt(sx * sx + sz * sz)
        if (slen < 0.05f) { sx = 1f; sz = 0f } else { sx /= slen; sz /= slen }
        val hw = baseWidth * 0.5f
        val hd = baseDepth * 0.5f
        val mx = ox + dx * length * 0.55f
        val my = oy + dy * length * 0.55f - droop * 0.35f
        val mz = oz + dz * length * 0.55f
        val tx = ox + dx * length
        val ty = oy + dy * length - droop
        val tz = oz + dz * length

        val tipR = (r * 0.94f).coerceIn(0f, 1f)
        val tipG = (g * 0.95f).coerceIn(0f, 1f)
        val tipB = (b * 0.98f).coerceIn(0f, 1f)

        // Two-segment tapered blade lock giving layered volume
        val bL_x = ox - sx * hw; val bL_z = oz - sz * hw
        val bR_x = ox + sx * hw; val bR_z = oz + sz * hw
        val bF_y = oy + hd
        val mL_x = mx - sx * hw * 0.68f; val mL_z = mz - sz * hw * 0.68f
        val mR_x = mx + sx * hw * 0.68f; val mR_z = mz + sz * hw * 0.68f

        addQuad(bL_x, oy, bL_z, bR_x, oy, bR_z, mR_x, my, mR_z, mL_x, my, mL_z, r, g, b)
        addQuad(bL_x, bF_y, bL_z, bR_x, bF_y, bR_z, mR_x, my + hd * 0.6f, mR_z, mL_x, my + hd * 0.6f, mL_z, tipR, tipG, tipB)
        addQuad(bL_x, oy, bL_z, mL_x, my, mL_z, mL_x, my + hd * 0.6f, mL_z, bL_x, bF_y, bL_z, tipR, tipG, tipB)
        addQuad(bR_x, bF_y, bR_z, mR_x, my + hd * 0.6f, mR_z, mR_x, my, mR_z, bR_x, oy, bR_z, tipR, tipG, tipB)
        addTri(mL_x, my, mL_z, mR_x, my, mR_z, tx, ty, tz, tipR, tipG, tipB)
        addTri(mL_x, my + hd * 0.6f, mL_z, tx, ty, tz, mR_x, my + hd * 0.6f, mR_z, r, g, b)
        addTri(mL_x, my, mL_z, tx, ty, tz, mL_x, my + hd * 0.6f, mL_z, tipR, tipG, tipB)
        addTri(mR_x, my + hd * 0.6f, mR_z, tx, ty, tz, mR_x, my, mR_z, tipR, tipG, tipB)
    }

    fun addTorusArc(
        cx: Float, cy: Float, cz: Float,
        majorR: Float, minorR: Float,
        startDeg: Float, endDeg: Float,
        segs: Int, r: Float, g: Float, b: Float,
    ) {
        val tubeSegs = 6
        for (i in 0 until segs) {
            val a0 = (startDeg + (endDeg - startDeg) * i / segs) * Math3D.DEG_TO_RAD
            val a1 = (startDeg + (endDeg - startDeg) * (i + 1) / segs) * Math3D.DEG_TO_RAD
            val ca0 = cos(a0); val sa0 = sin(a0)
            val ca1 = cos(a1); val sa1 = sin(a1)
            for (j in 0 until tubeSegs) {
                val b0 = (2.0 * PI * j / tubeSegs).toFloat()
                val b1 = (2.0 * PI * (j + 1) / tubeSegs).toFloat()
                val cb0 = cos(b0); val sb0 = sin(b0)
                val cb1 = cos(b1); val sb1 = sin(b1)

                val p00x = cx + (majorR + minorR * cb0) * ca0
                val p00y = cy + minorR * sb0
                val p00z = cz + (majorR + minorR * cb0) * sa0

                val p01x = cx + (majorR + minorR * cb1) * ca0
                val p01y = cy + minorR * sb1
                val p01z = cz + (majorR + minorR * cb1) * sa0

                val p11x = cx + (majorR + minorR * cb1) * ca1
                val p11y = cy + minorR * sb1
                val p11z = cz + (majorR + minorR * cb1) * sa1

                val p10x = cx + (majorR + minorR * cb0) * ca1
                val p10y = cy + minorR * sb0
                val p10z = cz + (majorR + minorR * cb0) * sa1

                addQuad(p00x, p00y, p00z, p10x, p10y, p10z, p11x, p11y, p11z, p01x, p01y, p01z, r, g, b)
            }
        }
    }

    fun build(): Mesh = Mesh(data.toFloatArray(), data.size / 9)
}
