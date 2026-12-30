package com.example.engine

import android.opengl.Matrix
import com.example.data.CarPaint
import com.example.data.VehicleSpec

/**
 * 4 original luxury 3D vehicles (Sedan, SUV, Supercar, Armored Boss SUV) with
 * rotating & steering wheels, glowing headlights, brake lights, custom paint,
 * gold grille accents, rear plate bar, and nitro exhaust flame cones.
 */
class VehicleRenderer {
    private val bodyMeshes = HashMap<Int, Mesh>()
    private val trimMeshes = HashMap<Int, Mesh>()
    private lateinit var wheelMesh: Mesh
    private lateinit var headlightMesh: Mesh
    private lateinit var brakeLightMesh: Mesh
    private lateinit var plateMesh: Mesh
    private lateinit var nitroFlameMesh: Mesh
    private lateinit var shadowMesh: Mesh

    private val mRoot = FloatArray(16)
    private val mPart = FloatArray(16)
    private val mTmp = FloatArray(16)
    private val mMvp = FloatArray(16)

    fun init() {
        bodyMeshes[0] = buildSedanBody()
        bodyMeshes[1] = buildSuvBody(armored = false)
        bodyMeshes[2] = buildSupercarBody()
        bodyMeshes[3] = buildSuvBody(armored = true)
        bodyMeshes[4] = buildSuperbikeBody()

        trimMeshes[0] = buildTrim(length = 4.9f, width = 2.04f, cabinH = 1.48f, armored = false, spoiler = false)
        trimMeshes[1] = buildTharTrim()
        trimMeshes[2] = buildTrim(length = 4.65f, width = 2.15f, cabinH = 1.18f, armored = false, spoiler = true)
        trimMeshes[3] = buildTrim(length = 5.35f, width = 2.38f, cabinH = 1.98f, armored = true, spoiler = false)
        trimMeshes[4] = buildSuperbikeTrim()

        wheelMesh = MeshBuilder().apply {
            addWheel(radius = 0.44f, width = 0.32f, segments = 14, 0.06f, 0.06f, 0.07f, 0.88f, 0.72f, 0.24f)
        }.build()

        headlightMesh = MeshBuilder().apply {
            addBox(-0.68f, 0.68f, 2.38f, 0.44f, 0.14f, 0.10f, 1.0f, 0.96f, 0.82f)
            addBox(0.68f, 0.68f, 2.38f, 0.44f, 0.14f, 0.10f, 1.0f, 0.96f, 0.82f)
        }.build()

        brakeLightMesh = MeshBuilder().apply {
            addBox(-0.72f, 0.72f, -2.38f, 0.50f, 0.12f, 0.10f, 1.0f, 0.15f, 0.18f)
            addBox(0.72f, 0.72f, -2.38f, 0.50f, 0.12f, 0.10f, 1.0f, 0.15f, 0.18f)
        }.build()

        plateMesh = MeshBuilder().apply {
            addBox(0f, 0.46f, -2.42f, 0.68f, 0.18f, 0.06f, 0.92f, 0.76f, 0.26f)
        }.build()

        nitroFlameMesh = MeshBuilder().apply {
            addTaperedBox(-0.52f, 0.38f, -2.85f, 0.18f, 0.9f, 0.04f, 0.04f, 0.18f, 0.25f, 0.82f, 1.0f)
            addTaperedBox(0.52f, 0.38f, -2.85f, 0.18f, 0.9f, 0.04f, 0.04f, 0.18f, 0.25f, 0.82f, 1.0f)
        }.build()

        shadowMesh = MeshBuilder().apply {
            addBox(0f, 0.02f, 0f, 2.5f, 0.01f, 5.4f, 0.02f, 0.02f, 0.03f)
        }.build()
    }

    private fun buildSedanBody(): Mesh = MeshBuilder().apply {
        addBox(0f, 0.64f, 0f, 2.04f, 0.62f, 4.88f, 1f, 1f, 1f)
        addTaperedBox(0f, 1.18f, -0.18f, 1.88f, 2.55f, 1.56f, 1.80f, 0.54f, 0.92f, 0.92f, 0.95f)
        // Hood sculpted ridge
        addTaperedBox(0f, 0.98f, 1.48f, 1.72f, 1.55f, 1.32f, 1.35f, 0.12f, 1f, 1f, 1f)
    }.build()

    private fun buildSuvBody(armored: Boolean): Mesh = MeshBuilder().apply {
        if (!armored) {
            // Iconic boxy Thar-style SUV silhouette (matches Photo 1!)
            addBox(0f, 0.78f, 0f, 2.08f, 0.68f, 4.35f, 1f, 1f, 1f)
            // Upright rugged off-road hardtop cabin
            addBox(0f, 1.56f, -0.36f, 1.98f, 0.92f, 2.65f, 0.96f, 0.96f, 0.98f)
            // Flared chunky wheel arches
            addBox(-1.10f, 0.62f, 1.38f, 0.26f, 0.36f, 0.98f, 0.92f, 0.92f, 0.95f)
            addBox(1.10f, 0.62f, 1.38f, 0.26f, 0.36f, 0.98f, 0.92f, 0.92f, 0.95f)
            addBox(-1.10f, 0.62f, -1.32f, 0.26f, 0.36f, 0.98f, 0.92f, 0.92f, 0.95f)
            addBox(1.10f, 0.62f, -1.32f, 0.26f, 0.36f, 0.98f, 0.92f, 0.92f, 0.95f)
        } else {
            val w = 2.38f; val l = 5.30f
            addBox(0f, 0.74f, 0f, w, 0.80f, l, 1f, 1f, 1f)
            addTaperedBox(0f, 1.46f, -0.25f, w * 0.92f, l * 0.70f, w * 0.82f, l * 0.62f, 0.78f, 0.94f, 0.94f, 0.96f)
            addBox(0f, 0.65f, l * 0.52f, w * 0.88f, 0.34f, 0.22f, 0.22f, 0.22f, 0.24f)
            addBox(0f, 1.92f, -0.25f, w * 0.76f, 0.10f, l * 0.52f, 0.18f, 0.18f, 0.22f)
        }
    }.build()

    private fun buildTharTrim(): Mesh = MeshBuilder().apply {
        val gR = 0.90f; val gG = 0.72f; val gB = 0.22f
        val glassR = 0.08f; val glassG = 0.12f; val glassB = 0.18f
        // Iconic vertical 7-slot off-road front grille + bumper
        addBox(0f, 0.84f, 2.20f, 1.38f, 0.54f, 0.08f, 0.08f, 0.09f, 0.11f)
        for (i in -3..3) {
            addBox(i * 0.16f, 0.84f, 2.25f, 0.055f, 0.44f, 0.04f, 0.18f, 0.19f, 0.22f)
        }
        addBox(0f, 0.46f, 2.34f, 2.28f, 0.24f, 0.28f, 0.08f, 0.08f, 0.10f)
        // Upright flat windshield & side glass
        addBox(0f, 1.56f, 0.98f, 1.76f, 0.72f, 0.08f, glassR, glassG, glassB)
        addBox(-1.0f, 1.56f, -0.36f, 0.05f, 0.64f, 2.30f, glassR, glassG, glassB)
        addBox(1.0f, 1.56f, -0.36f, 0.05f, 0.64f, 2.30f, glassR, glassG, glassB)
        // Chunky spare off-road tire on rear tailgate
        addCylinder(0f, 1.05f, -2.30f, 0.44f, 0.44f, 0.28f, 14, 0.07f, 0.07f, 0.08f)
        // Gold hood badge & side step trim
        addBox(0f, 1.13f, 2.08f, 0.42f, 0.06f, 0.06f, gR, gG, gB)
        addBox(-1.08f, 0.36f, 0f, 0.18f, 0.06f, 2.0f, 0.16f, 0.16f, 0.18f)
        addBox(1.08f, 0.36f, 0f, 0.18f, 0.06f, 2.0f, 0.16f, 0.16f, 0.18f)
    }.build()

    private fun buildSuperbikeBody(): Mesh = MeshBuilder().apply {
        // Sculpted superbike/cruiser frame, tank, fairing & tail
        addTaperedBox(0f, 0.84f, 0.18f, 0.42f, 0.92f, 0.34f, 0.62f, 0.38f, 1f, 1f, 1f) // fuel tank
        addTaperedBox(0f, 0.92f, 0.72f, 0.44f, 0.56f, 0.30f, 0.34f, 0.42f, 0.96f, 0.96f, 0.98f) // nose fairing
        addBox(0f, 0.72f, -0.52f, 0.34f, 0.16f, 0.92f, 0.12f, 0.12f, 0.14f) // leather seat
        addTaperedBox(0f, 0.86f, -0.98f, 0.32f, 0.48f, 0.18f, 0.28f, 0.18f, 1f, 1f, 1f) // sharp tail
        addBox(0f, 0.46f, 0f, 0.32f, 0.38f, 0.96f, 0.14f, 0.14f, 0.17f) // engine block
    }.build()

    private fun buildSuperbikeTrim(): Mesh = MeshBuilder().apply {
        val gR = 0.94f; val gG = 0.76f; val gB = 0.24f
        // Twin angled chrome front forks
        addTaperedBox(-0.14f, 0.66f, 0.94f, 0.05f, 0.06f, 0.05f, 0.06f, 0.78f, gR, gG, gB)
        addTaperedBox(0.14f, 0.66f, 0.94f, 0.05f, 0.06f, 0.05f, 0.06f, 0.78f, gR, gG, gB)
        // Wide cruiser handlebars
        addBox(0f, 1.08f, 0.64f, 0.84f, 0.05f, 0.06f, 0.86f, 0.88f, 0.92f)
        // Twin gold exhaust pipes
        addBox(-0.24f, 0.44f, -0.66f, 0.09f, 0.09f, 0.92f, gR, gG, gB)
        addBox(0.24f, 0.44f, -0.66f, 0.09f, 0.09f, 0.92f, gR, gG, gB)
    }.build()

    private fun buildSupercarBody(): Mesh = MeshBuilder().apply {
        addTaperedBox(0f, 0.52f, 0f, 2.18f, 4.66f, 2.02f, 4.35f, 0.48f, 1f, 1f, 1f)
        addTaperedBox(0f, 0.92f, -0.15f, 1.72f, 2.15f, 1.38f, 1.40f, 0.42f, 0.95f, 0.95f, 0.98f)
        addBox(0f, 0.62f, 1.75f, 2.05f, 0.16f, 1.1f, 1f, 1f, 1f)
    }.build()

    private fun buildTrim(length: Float, width: Float, cabinH: Float, armored: Boolean, spoiler: Boolean): Mesh = MeshBuilder().apply {
        val gR = 0.90f; val gG = 0.72f; val gB = 0.22f
        val glassR = 0.08f; val glassG = 0.11f; val glassB = 0.16f
        // Royal chrome/gold front vertical grille
        addBox(0f, 0.68f, length * 0.50f, width * 0.42f, 0.38f, 0.08f, gR, gG, gB)
        for (i in -3..3) {
            addBox(i * 0.11f, 0.68f, length * 0.505f + 0.02f, 0.022f, 0.36f, 0.05f, 0.14f, 0.12f, 0.08f)
        }
        // Tinted windshield & rear window
        addTaperedBox(0f, cabinH * 0.78f, 0.85f, width * 0.78f, 0.12f, width * 0.68f, 0.10f, 0.42f, glassR, glassG, glassB)
        addTaperedBox(0f, cabinH * 0.78f, -1.15f, width * 0.76f, 0.12f, width * 0.66f, 0.10f, 0.38f, glassR, glassG, glassB)
        // Side skirt gold accent strip
        addBox(-width * 0.51f, 0.42f, 0f, 0.04f, 0.08f, length * 0.62f, gR, gG, gB)
        addBox(width * 0.51f, 0.42f, 0f, 0.04f, 0.08f, length * 0.62f, gR, gG, gB)
        // Gold hood ornament
        addBox(0f, 1.06f, length * 0.44f, 0.05f, 0.12f, 0.08f, gR, gG, gB)
        if (spoiler) {
            addBox(-0.68f, 0.92f, -2.02f, 0.08f, 0.28f, 0.22f, 0.12f, 0.12f, 0.15f)
            addBox(0.68f, 0.92f, -2.02f, 0.08f, 0.28f, 0.22f, 0.12f, 0.12f, 0.15f)
            addBox(0f, 1.08f, -2.06f, 1.98f, 0.06f, 0.36f, gR, gG, gB)
        }
        if (armored) {
            addBox(-width * 0.50f, 0.76f, 0f, 0.09f, 0.14f, length * 0.76f, gR, gG, gB)
            addBox(width * 0.50f, 0.76f, 0f, 0.09f, 0.14f, length * 0.76f, gR, gG, gB)
        }
    }.build()

    fun drawVehicle(
        shader: ShaderProgram,
        vp: FloatArray,
        spec: VehicleSpec,
        paint: CarPaint,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        pitchDeg: Float = 0f,
        rollDeg: Float = 0f,
        wheelSpinDeg: Float = 0f,
        steerDeg: Float = 0f,
        braking: Boolean = false,
        nitro: Boolean = false,
        scale: Float = 1.0f,
    ) {
        Math3D.setTransform(mRoot, x, y, z, ry = yawDeg, sx = scale, sy = scale, sz = scale)
        shadowMesh.draw(shader, mRoot, vp, mMvp, specStrength = 0f, emissive = 0.85f, rimStrength = 0f, alpha = 0.48f)

        Math3D.setTransform(mRoot, x, y, z, rx = pitchDeg, ry = yawDeg, rz = rollDeg, sx = scale, sy = scale, sz = scale)

        val body = bodyMeshes[spec.shapeKind] ?: bodyMeshes[0]!!
        val trim = trimMeshes[spec.shapeKind] ?: trimMeshes[0]!!

        body.draw(
            shader, mRoot, vp, mMvp,
            tintR = paint.r, tintG = paint.g, tintB = paint.b,
            specPower = paint.specPower, specStrength = 0.78f, rimStrength = 0.48f,
        )
        trim.draw(shader, mRoot, vp, mMvp, specPower = 68f, specStrength = 0.82f, rimStrength = 0.36f)
        headlightMesh.draw(shader, mRoot, vp, mMvp, emissive = 1.0f, specStrength = 0f, rimStrength = 0f)
        brakeLightMesh.draw(
            shader, mRoot, vp, mMvp,
            tintR = if (braking) 1.0f else 0.55f,
            tintG = if (braking) 0.25f else 0.08f,
            tintB = if (braking) 0.22f else 0.08f,
            emissive = if (braking) 1.0f else 0.6f,
        )
        plateMesh.draw(shader, mRoot, vp, mMvp, specPower = 80f, specStrength = 0.85f, emissive = 0.22f)

        if (nitro) {
            nitroFlameMesh.draw(shader, mRoot, vp, mMvp, emissive = 1.0f, specStrength = 0f, rimStrength = 0f, alpha = 0.88f)
        }

        // Rotating & steering wheels (2-wheel superbike layout when shapeKind == 4)
        val positions = if (spec.shapeKind == 4) {
            arrayOf(
                floatArrayOf(0f, 0.44f, 1.06f, steerDeg),
                floatArrayOf(0f, 0.44f, -0.96f, 0f),
            )
        } else {
            val wheelX = when (spec.shapeKind) {
                1 -> 1.08f
                3 -> 1.14f
                2 -> 1.02f
                else -> 0.98f
            }
            val frontZ = if (spec.shapeKind == 3) 1.66f else if (spec.shapeKind == 1) 1.38f else 1.48f
            val rearZ = if (spec.shapeKind == 3) -1.66f else if (spec.shapeKind == 1) -1.32f else -1.48f
            arrayOf(
                floatArrayOf(-wheelX, 0.44f, frontZ, steerDeg),
                floatArrayOf(wheelX, 0.44f, frontZ, steerDeg),
                floatArrayOf(-wheelX, 0.44f, rearZ, 0f),
                floatArrayOf(wheelX, 0.44f, rearZ, 0f),
            )
        }
        for (p in positions) {
            Matrix.setIdentityM(mPart, 0)
            Matrix.translateM(mPart, 0, p[0], p[1], p[2])
            if (p[3] != 0f) Matrix.rotateM(mPart, 0, p[3], 0f, 1f, 0f)
            Matrix.rotateM(mPart, 0, wheelSpinDeg, 1f, 0f, 0f)
            Matrix.multiplyMM(mTmp, 0, mRoot, 0, mPart, 0)
            wheelMesh.draw(shader, mTmp, vp, mMvp, specPower = 54f, specStrength = 0.55f, rimStrength = 0.25f)
        }
    }
}
