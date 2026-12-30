package com.example.engine

import android.opengl.Matrix
import com.example.data.SheruCostume
import com.example.data.VillainType
import kotlin.math.cos
import kotlin.math.sin

/**
 * Articulated procedural 3D character renderer.
 *
 * Sheru Bhai is built strictly from the official specification:
 * - Ivory-white & light cream lion face, strong muzzle, dark lion nose, golden/amber eyes
 * - Extremely thick, voluminous, multi-layered white & silver-white mane (40+ curved fur locks)
 * - Tall muscular athletic upright build
 * - Pure-white tailored three-piece luxury suit (blazer, waistcoat, shirt, fitted trousers)
 * - 3 layered heavy polished gold chains, gold wristwatch, gold cufflinks, rings, pocket square
 * - Iconic black aviator sunglasses (removable for emotional scenes)
 * - Pure-white luxury leather shoes with gold trim
 *
 * Ready for later GLB/GLTF swap via AssetRegistry.
 */
class CharacterRenderer {
    // Shared unit primitives
    private lateinit var sheruTorso: Mesh
    private lateinit var sheruTorsoFinal: Mesh
    private lateinit var sheruHead: Mesh
    private lateinit var sheruMane: Mesh
    private lateinit var sheruSunglasses: Mesh
    private lateinit var sheruArmLeft: Mesh
    private lateinit var sheruArmRight: Mesh
    private lateinit var sheruLeg: Mesh
    private lateinit var sheruBlaster: Mesh

    private lateinit var pantherHead: Mesh
    private lateinit var pantherTorso: Mesh
    private lateinit var tigerHead: Mesh
    private lateinit var tigerTorso: Mesh
    private lateinit var chhoteHead: Mesh
    private lateinit var chhoteTorso: Mesh
    private lateinit var guardHead: Mesh
    private lateinit var guardTorso: Mesh
    private lateinit var darkLimb: Mesh
    private lateinit var princeHead: Mesh
    private lateinit var princeBody: Mesh
    private lateinit var shadowBlob: Mesh

    private val mRoot = FloatArray(16)
    private val mPart = FloatArray(16)
    private val mTmp = FloatArray(16)
    private val mMvp = FloatArray(16)

    fun init() {
        sheruTorso = buildSheruTorso(goldTrim = false)
        sheruTorsoFinal = buildSheruTorso(goldTrim = true)
        sheruHead = buildSheruHead()
        sheruMane = buildSheruMane()
        sheruSunglasses = buildAviatorSunglasses()
        sheruArmLeft = buildSheruArm(hasWatch = true)
        sheruArmRight = buildSheruArm(hasWatch = false)
        sheruLeg = buildSheruLeg()
        sheruBlaster = buildStylizedBlaster()

        pantherHead = buildCatHead(0.08f, 0.08f, 0.11f, 0.92f, 0.2f, 0.22f, stripes = false)
        pantherTorso = buildSuitTorso(0.07f, 0.07f, 0.09f, 0.78f, 0.12f, 0.16f, heavyGold = false)
        tigerHead = buildCatHead(0.11f, 0.11f, 0.13f, 0.95f, 0.65f, 0.12f, stripes = true)
        tigerTorso = buildSuitTorso(0.10f, 0.10f, 0.12f, 0.78f, 0.80f, 0.86f, heavyGold = false)
        chhoteHead = buildCatHead(0.24f, 0.20f, 0.14f, 0.98f, 0.82f, 0.28f, stripes = false)
        chhoteTorso = buildSuitTorso(0.08f, 0.07f, 0.06f, 0.88f, 0.70f, 0.20f, heavyGold = true)

        guardHead = buildGuardHead()
        guardTorso = buildSuitTorso(0.14f, 0.15f, 0.19f, 0.88f, 0.22f, 0.24f, heavyGold = false)
        darkLimb = MeshBuilder().apply {
            addBox(0f, -0.28f, 0f, 0.18f, 0.56f, 0.18f, 0.10f, 0.10f, 0.13f)
            addBox(0f, -0.58f, 0.04f, 0.19f, 0.11f, 0.28f, 0.06f, 0.06f, 0.08f)
        }.build()

        princeHead = buildPrinceHead()
        princeBody = buildSuitTorso(0.96f, 0.95f, 0.92f, 0.90f, 0.72f, 0.22f, heavyGold = true)

        shadowBlob = MeshBuilder().apply {
            addCylinder(0f, 0.015f, 0f, 0.62f, 0.62f, 0.01f, 16, 0.01f, 0.01f, 0.02f)
        }.build()
    }

    private fun buildSheruTorso(goldTrim: Boolean): Mesh = MeshBuilder().apply {
        val wR = 0.96f; val wG = 0.96f; val wB = 0.97f // Pure luxury white suit
        val vR = 0.90f; val vG = 0.90f; val vB = 0.93f // Waistcoat subtle weave
        val gR = 0.89f; val gG = 0.70f; val gB = 0.22f // Polished royal gold

        // Broad athletic tailored blazer torso
        addTaperedBox(0f, 1.30f, 0f, 0.46f, 0.26f, 0.62f, 0.30f, 0.68f, wR, wG, wB)
        // Sculpted shoulder pads for authoritative Don silhouette
        addEllipsoid(-0.31f, 1.56f, 0f, 0.14f, 0.09f, 0.15f, 6, 8, wR, wG, wB)
        addEllipsoid(0.31f, 1.56f, 0f, 0.14f, 0.09f, 0.15f, 6, 8, wR, wG, wB)
        // Lower jacket skirt/flap
        addTaperedBox(0f, 0.92f, -0.02f, 0.50f, 0.28f, 0.46f, 0.26f, 0.22f, wR, wG, wB)
        // Waistcoat front panel + open pure-white shirt collar showing white lion chest fur (Photos 1 & 3)
        addTaperedBox(0f, 1.24f, 0.135f, 0.20f, 0.05f, 0.24f, 0.05f, 0.46f, vR, vG, vB)
        addTaperedBox(0f, 1.50f, 0.138f, 0.12f, 0.05f, 0.18f, 0.05f, 0.22f, 0.94f, 0.92f, 0.88f) // subtle white fur chest hint
        // Open crisp white shirt collar wings
        addTaperedBox(-0.105f, 1.56f, 0.155f, 0.07f, 0.045f, 0.04f, 0.05f, 0.14f, 1f, 1f, 1f)
        addTaperedBox(0.105f, 1.56f, 0.155f, 0.07f, 0.045f, 0.04f, 0.05f, 0.14f, 1f, 1f, 1f)
        // Blazer lapels (left & right structured peak lapels)
        addTaperedBox(-0.145f, 1.44f, 0.162f, 0.065f, 0.042f, 0.115f, 0.042f, 0.36f, 0.99f, 0.99f, 1.0f)
        addTaperedBox(0.145f, 1.44f, 0.162f, 0.065f, 0.042f, 0.115f, 0.042f, 0.36f, 0.99f, 0.99f, 1.0f)
        // Gold lapel brooch pin + hanging pocket chain + folded gold pocket square (Photo 1)
        addBox(0.145f, 1.53f, 0.186f, 0.032f, 0.032f, 0.02f, gR, gG, gB)
        addTorusArc(0.168f, 1.46f, 0.180f, 0.048f, 0.008f, 20f, 165f, 8, gR, gG, gB)
        addTaperedBox(0.185f, 1.45f, 0.170f, 0.082f, 0.025f, 0.060f, 0.02f, 0.068f, gR, gG, gB)
        // Gold waistcoat & blazer buttons
        for (i in 0..3) {
            addBox(0f, 1.10f + i * 0.088f, 0.178f, 0.026f, 0.026f, 0.018f, gR, gG, gB)
        }
        // THREE heavy layered Cuban gold chains draped across the open collar & chest!
        addTorusArc(0f, 1.52f, 0.095f, 0.132f, 0.019f, 16f, 164f, 14, gR, gG, gB)
        addTorusArc(0f, 1.44f, 0.105f, 0.156f, 0.022f, 12f, 168f, 14, 0.98f, 0.80f, 0.28f)
        addTorusArc(0f, 1.36f, 0.110f, 0.176f, 0.024f, 8f, 172f, 14, gR, gG, gB)
        // Neck column (ivory white lion fur)
        addCylinder(0f, 1.69f, 0.01f, 0.12f, 0.11f, 0.18f, 10, 0.95f, 0.93f, 0.89f)
        // Luxury belt with bold gold H-buckle (Photo 1)
        addBox(0f, 0.98f, 0.145f, 0.46f, 0.052f, 0.03f, 0.10f, 0.09f, 0.08f)
        addBox(-0.036f, 0.98f, 0.168f, 0.020f, 0.068f, 0.02f, gR, gG, gB)
        addBox(0.036f, 0.98f, 0.168f, 0.020f, 0.068f, 0.02f, gR, gG, gB)
        addBox(0f, 0.98f, 0.168f, 0.072f, 0.020f, 0.02f, gR, gG, gB)

        if (goldTrim) {
            // Final chapter royal gold-accented white outfit (epaulets + lapel piping + royal sash)
            addBox(-0.31f, 1.64f, 0f, 0.16f, 0.035f, 0.15f, gR, gG, gB)
            addBox(0.31f, 1.64f, 0f, 0.16f, 0.035f, 0.15f, gR, gG, gB)
            addBox(-0.19f, 1.44f, 0.172f, 0.02f, 0.36f, 0.02f, gR, gG, gB)
            addBox(0.19f, 1.44f, 0.172f, 0.02f, 0.36f, 0.02f, gR, gG, gB)
            addTaperedBox(0f, 0.92f, 0.145f, 0.52f, 0.02f, 0.48f, 0.02f, 0.03f, gR, gG, gB)
        }
    }.build()

    private fun buildSheruHead(): Mesh = MeshBuilder().apply {
        val furR = 0.96f; val furG = 0.94f; val furB = 0.89f // Ivory-white lion fur
        val creamR = 0.99f; val creamG = 0.97f; val creamB = 0.93f

        // Cranium
        addEllipsoid(0f, 0.04f, 0f, 0.195f, 0.215f, 0.20f, 10, 12, furR, furG, furB)
        // Cheekbones
        addEllipsoid(-0.12f, 0.00f, 0.09f, 0.08f, 0.07f, 0.08f, 6, 8, creamR, creamG, creamB)
        addEllipsoid(0.12f, 0.00f, 0.09f, 0.08f, 0.07f, 0.08f, 6, 8, creamR, creamG, creamB)
        // Strong projecting lion muzzle
        addEllipsoid(0f, -0.05f, 0.17f, 0.115f, 0.085f, 0.11f, 8, 10, creamR, creamG, creamB)
        // Upper muzzle bridge
        addTaperedBox(0f, 0.01f, 0.16f, 0.11f, 0.10f, 0.085f, 0.12f, 0.09f, furR, furG, furB)
        // Dignified square lion chin/jaw
        addEllipsoid(0f, -0.14f, 0.14f, 0.082f, 0.052f, 0.08f, 6, 8, furR, furG, furB)
        // Realistic dark lion nose
        addTaperedBox(0f, -0.015f, 0.265f, 0.042f, 0.03f, 0.078f, 0.04f, 0.048f, 0.12f, 0.09f, 0.09f)
        // Subtle dark mouth line
        addBox(0f, -0.088f, 0.245f, 0.09f, 0.012f, 0.02f, 0.16f, 0.12f, 0.12f)
        // Golden/amber lion eyes (visible when sunglasses removed)
        addEllipsoid(-0.08f, 0.06f, 0.175f, 0.030f, 0.022f, 0.02f, 6, 8, 0.88f, 0.62f, 0.12f)
        addEllipsoid(0.08f, 0.06f, 0.175f, 0.030f, 0.022f, 0.02f, 6, 8, 0.88f, 0.62f, 0.12f)
        addBox(-0.08f, 0.06f, 0.194f, 0.013f, 0.022f, 0.01f, 0.05f, 0.03f, 0.02f)
        addBox(0.08f, 0.06f, 0.194f, 0.013f, 0.022f, 0.01f, 0.05f, 0.03f, 0.02f)
        // Noble brow ridge
        addBox(-0.085f, 0.105f, 0.17f, 0.09f, 0.024f, 0.04f, 0.88f, 0.86f, 0.82f)
        addBox(0.085f, 0.105f, 0.17f, 0.09f, 0.024f, 0.04f, 0.88f, 0.86f, 0.82f)
        // Rounded white lion ears with warm inner ear
        addEllipsoid(-0.18f, 0.19f, -0.02f, 0.065f, 0.07f, 0.04f, 6, 8, furR, furG, furB)
        addEllipsoid(0.18f, 0.19f, -0.02f, 0.065f, 0.07f, 0.04f, 6, 8, furR, furG, furB)
        addEllipsoid(-0.18f, 0.19f, 0.005f, 0.035f, 0.04f, 0.02f, 4, 6, 0.78f, 0.68f, 0.64f)
        addEllipsoid(0.18f, 0.19f, 0.005f, 0.035f, 0.04f, 0.02f, 4, 6, 0.78f, 0.68f, 0.64f)
    }.build()

    /**
     * Signature massive voluminous white & silver-white layered lion mane built from 42 sculpted locks.
     */
    private fun buildSheruMane(): Mesh = MeshBuilder().apply {
        val pureW = floatArrayOf(0.98f, 0.98f, 1.0f)
        val silverW = floatArrayOf(0.84f, 0.86f, 0.90f)
        val ivoryW = floatArrayOf(0.95f, 0.93f, 0.89f)

        // Core lush mane shell so there are zero bald gaps from any camera angle
        addEllipsoid(0f, 0.05f, -0.07f, 0.34f, 0.34f, 0.27f, 10, 12, silverW[0], silverW[1], silverW[2])
        addEllipsoid(0f, -0.06f, -0.10f, 0.36f, 0.28f, 0.24f, 8, 10, pureW[0], pureW[1], pureW[2])

        // Crown halo locks sweeping dramatically upward & backward
        for (i in 0 until 14) {
            val angle = -110f + i * (220f / 13f)
            val rad = angle * Math3D.DEG_TO_RAD
            val ox = sin(rad) * 0.20f
            val oy = 0.16f + cos(rad) * 0.11f
            val oz = -0.03f - kotlin.math.abs(sin(rad)) * 0.06f
            val c = if (i % 3 == 0) pureW else if (i % 3 == 1) silverW else ivoryW
            addManeLock(
                ox, oy, oz,
                dirX = sin(rad) * 0.85f,
                dirY = 0.65f + cos(rad) * 0.35f,
                dirZ = -0.68f,
                length = 0.30f + (i % 2) * 0.06f,
                baseWidth = 0.14f,
                baseDepth = 0.09f,
                droop = 0.14f,
                c[0], c[1], c[2],
            )
        }

        // Cheek & side voluminous locks framing Sheru's face
        for (side in listOf(-1f, 1f)) {
            for (j in 0 until 7) {
                val y = 0.13f - j * 0.065f
                val ox = side * (0.19f + if (j in 2..4) 0.04f else 0f)
                val oz = 0.07f - j * 0.03f
                val c = if (j % 2 == 0) pureW else silverW
                addManeLock(
                    ox, y, oz,
                    dirX = side * 0.68f,
                    dirY = -0.25f - j * 0.05f,
                    dirZ = -0.45f,
                    length = 0.34f + (j % 3) * 0.05f,
                    baseWidth = 0.14f,
                    baseDepth = 0.09f,
                    droop = 0.20f,
                    c[0], c[1], c[2],
                )
            }
        }

        // Long cascading back & shoulder mane drapery
        for (k in 0 until 14) {
            val angle = -80f + k * (160f / 13f)
            val rad = angle * Math3D.DEG_TO_RAD
            val ox = sin(rad) * 0.28f
            val oy = 0.04f - kotlin.math.abs(sin(rad)) * 0.08f
            val oz = -0.14f - cos(rad) * 0.10f
            val c = if (k % 2 == 0) ivoryW else silverW
            addManeLock(
                ox, oy, oz,
                dirX = sin(rad) * 0.55f,
                dirY = -0.58f,
                dirZ = -0.55f,
                length = 0.42f + (k % 2) * 0.08f,
                baseWidth = 0.15f,
                baseDepth = 0.09f,
                droop = 0.24f,
                c[0], c[1], c[2],
            )
        }
    }.build()

    private fun buildAviatorSunglasses(): Mesh = MeshBuilder().apply {
        val gR = 0.92f; val gG = 0.74f; val gB = 0.24f
        val lensR = 0.03f; val lensG = 0.035f; val lensB = 0.05f
        // Dual teardrop aviator lenses
        addTaperedBox(-0.085f, 0.055f, 0.205f, 0.075f, 0.02f, 0.105f, 0.02f, 0.075f, lensR, lensG, lensB)
        addTaperedBox(0.085f, 0.055f, 0.205f, 0.075f, 0.02f, 0.105f, 0.02f, 0.075f, lensR, lensG, lensB)
        // Thin polished gold rim bars + double aviator bridge
        addBox(-0.085f, 0.095f, 0.208f, 0.112f, 0.012f, 0.022f, gR, gG, gB)
        addBox(0.085f, 0.095f, 0.208f, 0.112f, 0.012f, 0.022f, gR, gG, gB)
        addBox(0f, 0.095f, 0.208f, 0.07f, 0.010f, 0.022f, gR, gG, gB)
        addBox(0f, 0.068f, 0.212f, 0.065f, 0.009f, 0.018f, gR, gG, gB)
        // Temples going back toward ears
        addBox(-0.15f, 0.075f, 0.10f, 0.012f, 0.012f, 0.22f, gR, gG, gB)
        addBox(0.15f, 0.075f, 0.10f, 0.012f, 0.012f, 0.22f, gR, gG, gB)
    }.build()

    private fun buildSheruArm(hasWatch: Boolean): Mesh = MeshBuilder().apply {
        val wR = 0.96f; val wG = 0.96f; val wB = 0.98f
        val furR = 0.94f; val furG = 0.92f; val furB = 0.88f
        val gR = 0.90f; val gG = 0.72f; val gB = 0.24f
        // Upper arm sleeve
        addTaperedBox(0f, -0.17f, 0f, 0.16f, 0.16f, 0.19f, 0.19f, 0.34f, wR, wG, wB)
        // Forearm sleeve
        addTaperedBox(0f, -0.45f, 0.02f, 0.13f, 0.13f, 0.155f, 0.155f, 0.28f, wR, wG, wB)
        // Gold cufflink glint
        addBox(0.075f, -0.57f, 0.02f, 0.022f, 0.022f, 0.022f, gR, gG, gB)
        // Chunky gold wristwatch (left) OR gold Cuban bracelet (right) — Photos 1, 2 & 3
        if (hasWatch) {
            addCylinder(0f, -0.575f, 0.02f, 0.076f, 0.076f, 0.048f, 10, gR, gG, gB)
            addBox(0f, -0.575f, 0.095f, 0.060f, 0.055f, 0.022f, 0.96f, 0.82f, 0.34f)
        } else {
            addCylinder(0f, -0.575f, 0.02f, 0.072f, 0.072f, 0.032f, 10, gR, gG, gB)
        }
        // White lion hand + multiple gold signet rings (Photo 2)
        addEllipsoid(0f, -0.65f, 0.03f, 0.068f, 0.072f, 0.058f, 6, 8, furR, furG, furB)
        addBox(0.036f, -0.675f, 0.055f, 0.026f, 0.020f, 0.026f, gR, gG, gB)
        addBox(-0.026f, -0.680f, 0.055f, 0.022f, 0.018f, 0.022f, gR, gG, gB)
    }.build()

    private fun buildSheruLeg(): Mesh = MeshBuilder().apply {
        val wR = 0.96f; val wG = 0.96f; val wB = 0.98f
        val gR = 0.92f; val gG = 0.74f; val gB = 0.24f
        // Tailored fitted white trousers
        addTaperedBox(0f, -0.25f, 0f, 0.17f, 0.18f, 0.22f, 0.22f, 0.46f, wR, wG, wB)
        addTaperedBox(0f, -0.64f, 0f, 0.135f, 0.145f, 0.165f, 0.17f, 0.42f, wR, wG, wB)
        // Pure-white leather luxury shoes with gold crest buckle & shiny gold heel bar (Photos 1, 2 & 3)
        addTaperedBox(0f, -0.88f, 0.075f, 0.148f, 0.30f, 0.138f, 0.24f, 0.09f, 0.99f, 0.99f, 1.0f)
        addBox(0f, -0.92f, 0.075f, 0.152f, 0.026f, 0.305f, 0.14f, 0.12f, 0.10f)
        addBox(0f, -0.90f, -0.025f, 0.156f, 0.042f, 0.095f, gR, gG, gB) // signature gold heel bar!
        addBox(0f, -0.838f, 0.115f, 0.072f, 0.018f, 0.055f, gR, gG, gB) // gold loafer crest buckle!
    }.build()

    private fun buildStylizedBlaster(): Mesh = MeshBuilder().apply {
        addBox(0f, 0f, 0.14f, 0.055f, 0.085f, 0.34f, 0.14f, 0.14f, 0.17f)
        addBox(0f, 0.048f, 0.16f, 0.036f, 0.018f, 0.28f, 0.90f, 0.72f, 0.22f)
        addBox(0f, -0.07f, 0.03f, 0.048f, 0.12f, 0.07f, 0.22f, 0.18f, 0.12f)
    }.build()

    private fun buildCatHead(
        baseR: Float, baseG: Float, baseB: Float,
        eyeR: Float, eyeG: Float, eyeB: Float,
        stripes: Boolean,
    ): Mesh = MeshBuilder().apply {
        addEllipsoid(0f, 0.04f, 0f, 0.19f, 0.20f, 0.19f, 8, 10, baseR, baseG, baseB)
        addEllipsoid(0f, -0.04f, 0.15f, 0.11f, 0.075f, 0.10f, 6, 8, baseR * 1.15f, baseG * 1.15f, baseB * 1.15f)
        // Pointed cat ears
        addTaperedBox(-0.14f, 0.21f, -0.01f, 0.08f, 0.05f, 0.02f, 0.02f, 0.12f, baseR, baseG, baseB)
        addTaperedBox(0.14f, 0.21f, -0.01f, 0.08f, 0.05f, 0.02f, 0.02f, 0.12f, baseR, baseG, baseB)
        // Glowing sharp eyes
        addBox(-0.075f, 0.06f, 0.175f, 0.048f, 0.024f, 0.02f, eyeR, eyeG, eyeB)
        addBox(0.075f, 0.06f, 0.175f, 0.048f, 0.024f, 0.02f, eyeR, eyeG, eyeB)
        addBox(0f, -0.01f, 0.24f, 0.055f, 0.036f, 0.025f, 0.04f, 0.04f, 0.05f)
        if (stripes) {
            for (s in -1..1) {
                addBox(s * 0.07f, 0.14f, 0.12f, 0.022f, 0.09f, 0.08f, 0.02f, 0.02f, 0.03f)
            }
            addBox(-0.17f, 0.02f, 0.06f, 0.03f, 0.025f, 0.14f, 0.35f, 0.38f, 0.44f)
            addBox(0.17f, 0.02f, 0.06f, 0.03f, 0.025f, 0.14f, 0.35f, 0.38f, 0.44f)
        }
    }.build()

    private fun buildSuitTorso(
        suitR: Float, suitG: Float, suitB: Float,
        accentR: Float, accentG: Float, accentB: Float,
        heavyGold: Boolean,
    ): Mesh = MeshBuilder().apply {
        addTaperedBox(0f, 1.28f, 0f, 0.42f, 0.24f, 0.56f, 0.28f, 0.64f, suitR, suitG, suitB)
        addTaperedBox(0f, 0.92f, 0f, 0.44f, 0.25f, 0.42f, 0.24f, 0.20f, suitR, suitG, suitB)
        addBox(0f, 1.38f, 0.155f, 0.07f, 0.36f, 0.03f, accentR, accentG, accentB)
        addCylinder(0f, 1.66f, 0f, 0.11f, 0.10f, 0.16f, 8, suitR * 0.8f, suitG * 0.8f, suitB * 0.8f)
        if (heavyGold) {
            addTorusArc(0f, 1.46f, 0.09f, 0.14f, 0.02f, 14f, 166f, 10, accentR, accentG, accentB)
        }
    }.build()

    private fun buildGuardHead(): Mesh = MeshBuilder().apply {
        addEllipsoid(0f, 0.02f, 0f, 0.165f, 0.18f, 0.17f, 8, 8, 0.14f, 0.15f, 0.19f)
        addBox(0f, 0.04f, 0.155f, 0.20f, 0.055f, 0.05f, 0.95f, 0.22f, 0.24f) // glowing visor
    }.build()

    private fun buildPrinceHead(): Mesh = MeshBuilder().apply {
        val furR = 0.98f; val furG = 0.96f; val furB = 0.91f
        addEllipsoid(0f, 0.03f, 0f, 0.17f, 0.18f, 0.17f, 8, 10, furR, furG, furB)
        addEllipsoid(0f, -0.04f, 0.14f, 0.09f, 0.065f, 0.08f, 6, 8, 1f, 0.98f, 0.94f)
        addEllipsoid(-0.14f, 0.17f, 0f, 0.055f, 0.06f, 0.035f, 5, 6, furR, furG, furB)
        addEllipsoid(0.14f, 0.17f, 0f, 0.055f, 0.06f, 0.035f, 5, 6, furR, furG, furB)
        // Small crown tuft + bright amber eyes
        addBox(-0.06f, 0.05f, 0.155f, 0.035f, 0.03f, 0.02f, 0.90f, 0.65f, 0.15f)
        addBox(0.06f, 0.05f, 0.155f, 0.035f, 0.03f, 0.02f, 0.90f, 0.65f, 0.15f)
        addBox(0f, -0.01f, 0.21f, 0.042f, 0.03f, 0.02f, 0.14f, 0.10f, 0.10f)
        // Mini golden crown band
        addCylinder(0f, 0.19f, 0f, 0.11f, 0.13f, 0.06f, 8, 0.94f, 0.76f, 0.22f)
    }.build()

    fun drawSheru(
        shader: ShaderProgram,
        vp: FloatArray,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        walkPhase: Float,
        speedRatio: Float,
        timeSec: Float,
        costume: SheruCostume,
        sunglassesOn: Boolean,
        holdingBlaster: Boolean = false,
        victoryPose: Boolean = false,
        scale: Float = 1.08f,
    ) {
        // Ground contact shadow
        Math3D.setTransform(mRoot, x, y, z, sx = scale * 1.1f, sz = scale * 1.1f)
        shadowBlob.draw(shader, mRoot, vp, mMvp, specStrength = 0f, emissive = 0.85f, rimStrength = 0f, alpha = 0.45f)

        val breath = sin(timeSec * 2.2f) * 0.018f
        val bob = kotlin.math.abs(sin(walkPhase)) * 0.06f * speedRatio.coerceIn(0f, 1.4f)
        val swing = sin(walkPhase) * 28f * speedRatio.coerceIn(0f, 1.4f)
        val isFinal = costume == SheruCostume.FINAL_CHAPTER

        Math3D.setTransform(mRoot, x, y + bob, z, ry = yawDeg, sx = scale, sy = scale, sz = scale)

        // Torso
        Matrix.setIdentityM(mPart, 0)
        Matrix.translateM(mPart, 0, 0f, breath, 0f)
        Matrix.multiplyMM(mTmp, 0, mRoot, 0, mPart, 0)
        val torsoMesh = if (isFinal) sheruTorsoFinal else sheruTorso
        torsoMesh.draw(shader, mTmp, vp, mMvp, specPower = 36f, specStrength = 0.40f, rimStrength = 0.42f)

        // Head + thick signature flowing white mane + removable black aviators
        val headBob = sin(timeSec * 1.1f) * 5f
        Matrix.setIdentityM(mPart, 0)
        Matrix.translateM(mPart, 0, 0f, 1.94f + breath, 0.02f)
        Matrix.rotateM(mPart, 0, headBob, 0f, 1f, 0f)
        Matrix.multiplyMM(mTmp, 0, mRoot, 0, mPart, 0)
        sheruMane.draw(shader, mTmp, vp, mMvp, specPower = 18f, specStrength = 0.25f, rimStrength = 0.55f)
        sheruHead.draw(shader, mTmp, vp, mMvp, specPower = 20f, specStrength = 0.22f, rimStrength = 0.35f)
        if (sunglassesOn) {
            sheruSunglasses.draw(shader, mTmp, vp, mMvp, specPower = 90f, specStrength = 0.95f, rimStrength = 0.45f)
        }

        // Left arm (with gold wristwatch)
        val leftSwing = if (victoryPose) -140f else -swing
        Matrix.setIdentityM(mPart, 0)
        Matrix.translateM(mPart, 0, -0.39f, 1.56f + breath, 0f)
        Matrix.rotateM(mPart, 0, leftSwing, 1f, 0f, 0f)
        if (victoryPose) Matrix.rotateM(mPart, 0, -18f, 0f, 0f, 1f)
        Matrix.multiplyMM(mTmp, 0, mRoot, 0, mPart, 0)
        sheruArmLeft.draw(shader, mTmp, vp, mMvp, specPower = 42f, specStrength = 0.38f, rimStrength = 0.35f)

        // Right arm (holds stylized blaster in action mode)
        val rightSwing = if (holdingBlaster) -78f else if (victoryPose) -135f else swing
        Matrix.setIdentityM(mPart, 0)
        Matrix.translateM(mPart, 0, 0.39f, 1.56f + breath, 0f)
        Matrix.rotateM(mPart, 0, rightSwing, 1f, 0f, 0f)
        if (victoryPose) Matrix.rotateM(mPart, 0, 18f, 0f, 0f, 1f)
        Matrix.multiplyMM(mTmp, 0, mRoot, 0, mPart, 0)
        sheruArmRight.draw(shader, mTmp, vp, mMvp, specPower = 42f, specStrength = 0.38f, rimStrength = 0.35f)

        if (holdingBlaster) {
            Matrix.setIdentityM(mPart, 0)
            Matrix.translateM(mPart, 0, 0f, -0.62f, 0.08f)
            Matrix.rotateM(mPart, 0, 78f, 1f, 0f, 0f)
            Matrix.multiplyMM(mTmp, 0, mTmp, 0, mPart, 0)
            sheruBlaster.draw(shader, mTmp, vp, mMvp, specPower = 72f, specStrength = 0.65f, rimStrength = 0.35f)
        }

        // Legs
        Matrix.setIdentityM(mPart, 0)
        Matrix.translateM(mPart, 0, -0.145f, 0.92f, 0f)
        Matrix.rotateM(mPart, 0, swing * 0.95f, 1f, 0f, 0f)
        Matrix.multiplyMM(mTmp, 0, mRoot, 0, mPart, 0)
        sheruLeg.draw(shader, mTmp, vp, mMvp, specPower = 30f, specStrength = 0.28f, rimStrength = 0.3f)

        Matrix.setIdentityM(mPart, 0)
        Matrix.translateM(mPart, 0, 0.145f, 0.92f, 0f)
        Matrix.rotateM(mPart, 0, -swing * 0.95f, 1f, 0f, 0f)
        Matrix.multiplyMM(mTmp, 0, mRoot, 0, mPart, 0)
        sheruLeg.draw(shader, mTmp, vp, mMvp, specPower = 30f, specStrength = 0.28f, rimStrength = 0.3f)
    }

    fun drawVillain(
        shader: ShaderProgram,
        vp: FloatArray,
        villain: VillainType,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        walkPhase: Float,
        timeSec: Float,
        hitFlash: Float = 0f,
    ) {
        val scale = when (villain) {
            VillainType.BLACK_PANTHER -> 1.12f
            VillainType.BLACK_TIGER -> 1.18f
            VillainType.CHHOTE_BOSS -> 0.86f
        }
        val head = when (villain) {
            VillainType.BLACK_PANTHER -> pantherHead
            VillainType.BLACK_TIGER -> tigerHead
            VillainType.CHHOTE_BOSS -> chhoteHead
        }
        val torso = when (villain) {
            VillainType.BLACK_PANTHER -> pantherTorso
            VillainType.BLACK_TIGER -> tigerTorso
            VillainType.CHHOTE_BOSS -> chhoteTorso
        }
        val tintR = 1f + hitFlash * 0.8f
        val tintG = 1f - hitFlash * 0.4f
        val tintB = 1f - hitFlash * 0.4f
        drawSimpleHumanoid(shader, vp, head, torso, x, y, z, yawDeg, walkPhase, timeSec, scale, tintR, tintG, tintB)
    }

    fun drawGuard(
        shader: ShaderProgram,
        vp: FloatArray,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        walkPhase: Float,
        timeSec: Float,
        hitFlash: Float = 0f,
    ) {
        drawSimpleHumanoid(
            shader, vp, guardHead, guardTorso, x, y, z, yawDeg, walkPhase, timeSec, 1.0f,
            1f + hitFlash * 0.8f, 1f - hitFlash * 0.4f, 1f - hitFlash * 0.4f,
        )
    }

    fun drawPrince(
        shader: ShaderProgram,
        vp: FloatArray,
        x: Float, y: Float, z: Float,
        timeSec: Float,
    ) {
        drawSimpleHumanoid(shader, vp, princeHead, princeBody, x, y, z, sin(timeSec) * 18f, 0f, timeSec, 0.72f, 1f, 1f, 1f)
    }

    private fun drawSimpleHumanoid(
        shader: ShaderProgram,
        vp: FloatArray,
        head: Mesh,
        torso: Mesh,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        walkPhase: Float,
        timeSec: Float,
        scale: Float,
        tr: Float, tg: Float, tb: Float,
    ) {
        Math3D.setTransform(mRoot, x, y, z, sx = scale, sz = scale)
        shadowBlob.draw(shader, mRoot, vp, mMvp, specStrength = 0f, emissive = 0.85f, rimStrength = 0f, alpha = 0.4f)

        val breath = sin(timeSec * 2.5f) * 0.014f
        val swing = sin(walkPhase) * 24f
        Math3D.setTransform(mRoot, x, y + breath, z, ry = yawDeg, sx = scale, sy = scale, sz = scale)
        torso.draw(shader, mRoot, vp, mMvp, tintR = tr, tintG = tg, tintB = tb, specPower = 28f, specStrength = 0.35f, rimStrength = 0.35f)

        Matrix.setIdentityM(mPart, 0)
        Matrix.translateM(mPart, 0, 0f, 1.90f, 0f)
        Matrix.multiplyMM(mTmp, 0, mRoot, 0, mPart, 0)
        head.draw(shader, mTmp, vp, mMvp, tintR = tr, tintG = tg, tintB = tb, specPower = 26f, specStrength = 0.35f, rimStrength = 0.4f)

        for (side in listOf(-1f, 1f)) {
            Matrix.setIdentityM(mPart, 0)
            Matrix.translateM(mPart, 0, side * 0.34f, 1.50f, 0f)
            Matrix.rotateM(mPart, 0, side * swing, 1f, 0f, 0f)
            Matrix.multiplyMM(mTmp, 0, mRoot, 0, mPart, 0)
            darkLimb.draw(shader, mTmp, vp, mMvp, tintR = tr, tintG = tg, tintB = tb, specPower = 18f, specStrength = 0.2f)

            Matrix.setIdentityM(mPart, 0)
            Matrix.translateM(mPart, 0, side * 0.14f, 0.72f, 0f)
            Matrix.rotateM(mPart, 0, -side * swing, 1f, 0f, 0f)
            Matrix.multiplyMM(mTmp, 0, mRoot, 0, mPart, 0)
            darkLimb.draw(shader, mTmp, vp, mMvp, tintR = tr, tintG = tg, tintB = tb, specPower = 18f, specStrength = 0.2f)
        }
    }
}
