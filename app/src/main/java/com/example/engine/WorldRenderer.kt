package com.example.engine

import android.opengl.GLES20
import com.example.data.AuctionLot
import com.example.data.GraphicsQuality
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders the 3D environments:
 * - Modern Luxury City (asphalt highway, lane markings, curbs, sidewalks, skyscrapers with lit windows,
 *   streetlights, roadside trees, highway barriers, wet reflective puddles in Rain mode, grand Royal Palace)
 * - Billionaire Underground Auction Hall (marble columns, velvet stage, spotlight cones, spinning Crown/Diamond/Scepter, animated Gavel)
 * - Luxury Garage Showroom (circular gold-ringed turntable platform, arch walls)
 */
class WorldRenderer {
    private lateinit var roadMesh: Mesh
    private lateinit var sidewalkMesh: Mesh
    private lateinit var puddleMesh: Mesh
    private lateinit var palaceMesh: Mesh
    private lateinit var towerMesh: Mesh
    private lateinit var towerWindowsMesh: Mesh
    private lateinit var lampPoleMesh: Mesh
    private lateinit var lampGlowMesh: Mesh
    private lateinit var treeMesh: Mesh
    private lateinit var checkpointRingMesh: Mesh
    private lateinit var clueCrateMesh: Mesh
    private lateinit var rainDropMesh: Mesh
    private lateinit var sparkMesh: Mesh
    private lateinit var auctionHallMesh: Mesh
    private lateinit var gavelMesh: Mesh
    private lateinit var crownMesh: Mesh
    private lateinit var diamondMesh: Mesh
    private lateinit var garageStageMesh: Mesh

    private val mModel = FloatArray(16)
    private val mMvp = FloatArray(16)

    private data class BuildingDef(val x: Float, val z: Float, val w: Float, val h: Float, val d: Float, val r: Float, val g: Float, val b: Float)
    private val buildings = ArrayList<BuildingDef>()
    private val lampPositions = ArrayList<Pair<Float, Float>>()
    private val treePositions = ArrayList<Pair<Float, Float>>()
    private val rainSeeds = FloatArray(200 * 3)

    fun init() {
        roadMesh = buildRoadGrid()
        sidewalkMesh = buildSidewalks()
        puddleMesh = buildPuddles()
        palaceMesh = buildRoyalPalace()
        towerMesh = MeshBuilder().apply {
            addBox(0f, 0.5f, 0f, 1f, 1f, 1f, 1f, 1f, 1f)
            // Crown rooftop trim
            addBox(0f, 1.015f, 0f, 1.03f, 0.03f, 1.03f, 0.88f, 0.72f, 0.25f)
        }.build()
        towerWindowsMesh = buildTowerWindows()
        lampPoleMesh = MeshBuilder().apply {
            addCylinder(0f, 3.2f, 0f, 0.08f, 0.06f, 6.4f, 6, 0.14f, 0.15f, 0.18f)
            addBox(0.65f, 6.35f, 0f, 1.4f, 0.10f, 0.14f, 0.16f, 0.17f, 0.20f)
        }.build()
        lampGlowMesh = MeshBuilder().apply {
            addBox(1.25f, 6.26f, 0f, 0.42f, 0.10f, 0.24f, 1.0f, 0.88f, 0.62f)
        }.build()
        treeMesh = MeshBuilder().apply {
            addCylinder(0f, 1.2f, 0f, 0.20f, 0.14f, 2.4f, 6, 0.34f, 0.22f, 0.14f)
            addEllipsoid(0f, 3.2f, 0f, 1.45f, 1.22f, 1.45f, 6, 8, 0.16f, 0.54f, 0.22f)
            addEllipsoid(0.35f, 3.95f, 0.25f, 0.96f, 0.85f, 0.96f, 5, 7, 0.24f, 0.66f, 0.28f)
        }.build()
        checkpointRingMesh = MeshBuilder().apply {
            addTorusArc(0f, 1.4f, 0f, 3.4f, 0.18f, 0f, 360f, 24, 0.96f, 0.78f, 0.24f)
            addCylinder(-3.2f, 1.4f, 0f, 0.14f, 0.14f, 2.8f, 6, 0.95f, 0.76f, 0.22f)
            addCylinder(3.2f, 1.4f, 0f, 0.14f, 0.14f, 2.8f, 6, 0.95f, 0.76f, 0.22f)
        }.build()
        clueCrateMesh = MeshBuilder().apply {
            addBox(0f, 0.45f, 0f, 0.72f, 0.46f, 0.50f, 0.92f, 0.74f, 0.24f)
            addBox(0f, 0.45f, 0.26f, 0.24f, 0.18f, 0.05f, 0.98f, 0.96f, 0.88f)
        }.build()
        rainDropMesh = MeshBuilder().apply {
            addBox(0f, 0f, 0f, 0.03f, 1.35f, 0.03f, 0.68f, 0.78f, 0.95f)
        }.build()
        sparkMesh = MeshBuilder().apply {
            addBox(0f, 0f, 0f, 0.22f, 0.22f, 0.22f, 1f, 1f, 1f)
        }.build()

        auctionHallMesh = buildAuctionHall()
        gavelMesh = MeshBuilder().apply {
            addCylinder(0f, 0f, 0.55f, 0.055f, 0.05f, 0.95f, 8, 0.32f, 0.18f, 0.10f)
            addBox(0f, 0f, 1.05f, 0.46f, 0.20f, 0.20f, 0.92f, 0.74f, 0.22f)
        }.build()
        crownMesh = buildRoyalCrown()
        diamondMesh = buildDiamondDisplay()
        garageStageMesh = buildGarageStage()

        // Generate city skyline around the main grand boulevard (Z = -180 .. +180)
        val rng = Random(786)
        for (i in -6..6) {
            val z = i * 26f
            // Left skyscraper row
            val hl = 18f + rng.nextFloat() * 34f
            buildings.add(BuildingDef(-26f - rng.nextFloat() * 8f, z, 12f + rng.nextFloat() * 6f, hl, 14f + rng.nextFloat() * 6f, 0.12f, 0.14f, 0.20f))
            // Right skyscraper row
            val hr = 20f + rng.nextFloat() * 36f
            buildings.add(BuildingDef(26f + rng.nextFloat() * 8f, z, 12f + rng.nextFloat() * 6f, hr, 14f + rng.nextFloat() * 6f, 0.10f, 0.12f, 0.18f))

            if (i % 2 == 0) {
                lampPositions.add(Pair(-10.5f, z))
                lampPositions.add(Pair(10.5f, z))
            }
            if (i != 0) {
                treePositions.add(Pair(-13.8f, z + 10f))
                treePositions.add(Pair(13.8f, z + 10f))
            }
        }
        // Distant skyline silhouettes
        for (k in -8..8) {
            buildings.add(BuildingDef(k * 18f, -195f - rng.nextFloat() * 30f, 13f, 28f + rng.nextFloat() * 48f, 14f, 0.08f, 0.10f, 0.16f))
        }
        for (i in 0 until 200) {
            rainSeeds[i * 3] = (rng.nextFloat() - 0.5f) * 34f
            rainSeeds[i * 3 + 1] = rng.nextFloat() * 20f
            rainSeeds[i * 3 + 2] = (rng.nextFloat() - 0.5f) * 34f
        }
    }

    private fun buildRoadGrid(): Mesh = MeshBuilder().apply {
        // Large base city ground
        addBox(0f, -0.06f, 0f, 420f, 0.08f, 480f, 0.09f, 0.10f, 0.11f)
        // Main dark asphalt luxury highway running north-south
        addBox(0f, -0.01f, 0f, 19.5f, 0.03f, 420f, 0.11f, 0.12f, 0.14f)
        // Cross avenue at Z=0
        addBox(0f, -0.008f, 0f, 200f, 0.03f, 16f, 0.11f, 0.12f, 0.14f)
        // Crisp dashed white lane markings + royal gold double centerline
        for (z in -180..180 step 10) {
            addBox(-0.22f, 0.015f, z.toFloat(), 0.14f, 0.01f, 9.2f, 0.88f, 0.72f, 0.24f)
            addBox(0.22f, 0.015f, z.toFloat(), 0.14f, 0.01f, 9.2f, 0.88f, 0.72f, 0.24f)
            addBox(-4.8f, 0.015f, z.toFloat(), 0.16f, 0.01f, 4.4f, 0.90f, 0.92f, 0.95f)
            addBox(4.8f, 0.015f, z.toFloat(), 0.16f, 0.01f, 4.4f, 0.90f, 0.92f, 0.95f)
        }
    }.build()

    private fun buildSidewalks(): Mesh = MeshBuilder().apply {
        addBox(-12.8f, 0.12f, 0f, 6.2f, 0.24f, 380f, 0.24f, 0.25f, 0.28f)
        addBox(12.8f, 0.12f, 0f, 6.2f, 0.24f, 380f, 0.24f, 0.25f, 0.28f)
        // Subtle metallic curb trim
        addBox(-9.72f, 0.22f, 0f, 0.18f, 0.08f, 380f, 0.76f, 0.62f, 0.22f)
        addBox(9.72f, 0.22f, 0f, 0.18f, 0.08f, 380f, 0.76f, 0.62f, 0.22f)
    }.build()

    private fun buildPuddles(): Mesh = MeshBuilder().apply {
        val spots = listOf(-4f to 8f, 3.5f to -14f, -2f to -38f, 5f to 24f, -5.5f to 40f, 1.5f to -64f)
        for ((px, pz) in spots) {
            addCylinder(px, 0.018f, pz, 2.8f, 2.8f, 0.008f, 12, 0.36f, 0.44f, 0.60f)
        }
    }.build()

    private fun buildTowerWindows(): Mesh = MeshBuilder().apply {
        for (row in 1..6) {
            val y = row * 0.135f
            for (col in -1..1) {
                addBox(col * 0.28f, y, 0.508f, 0.18f, 0.06f, 0.012f, 1.0f, 0.88f, 0.58f)
                addBox(col * 0.28f, y, -0.508f, 0.18f, 0.06f, 0.012f, 0.90f, 0.82f, 0.62f)
            }
        }
    }.build()

    private fun buildRoyalPalace(): Mesh = MeshBuilder().apply {
        // Grand ivory & gold royal palace at the end of the boulevard
        addBox(0f, 6f, 0f, 34f, 12f, 16f, 0.92f, 0.89f, 0.83f)
        addBox(0f, 12.2f, 0f, 35.5f, 0.8f, 17f, 0.90f, 0.72f, 0.24f)
        // Central grand golden dome
        addEllipsoid(0f, 13.8f, 0f, 7.5f, 6.2f, 6.5f, 10, 12, 0.90f, 0.72f, 0.22f)
        addCylinder(0f, 20.5f, 0f, 0.3f, 0.08f, 3.2f, 6, 1.0f, 0.86f, 0.35f)
        // Flank domes
        addEllipsoid(-12f, 13.0f, 0f, 3.6f, 3.4f, 3.6f, 8, 10, 0.88f, 0.70f, 0.22f)
        addEllipsoid(12f, 13.0f, 0f, 3.6f, 3.4f, 3.6f, 8, 10, 0.88f, 0.70f, 0.22f)
        // Golden colonnade pillars
        for (i in -4..4) {
            addCylinder(i * 3.4f, 5.2f, 8.6f, 0.55f, 0.50f, 10.4f, 8, 0.94f, 0.91f, 0.86f)
        }
        // Royal red carpet entrance stairs
        addBox(0f, 0.35f, 11.5f, 10f, 0.65f, 6.5f, 0.58f, 0.08f, 0.12f)
    }.build()

    private fun buildAuctionHall(): Mesh = MeshBuilder().apply {
        // Obsidian marble floor
        addBox(0f, -0.05f, 0f, 28f, 0.1f, 28f, 0.06f, 0.065f, 0.09f)
        // Velvet crimson circular auction stage + gleaming gold ring
        addCylinder(0f, 0.30f, 0f, 5.2f, 5.0f, 0.6f, 24, 0.32f, 0.05f, 0.08f)
        addTorusArc(0f, 0.61f, 0f, 5.0f, 0.09f, 0f, 360f, 24, 0.94f, 0.76f, 0.24f)
        // Display pedestal in center
        addCylinder(0f, 1.25f, 0f, 0.85f, 0.72f, 1.35f, 12, 0.09f, 0.09f, 0.12f)
        addBox(0f, 1.94f, 0f, 1.5f, 0.08f, 1.5f, 0.92f, 0.74f, 0.22f)
        // Back wall with brass arch ribs
        addBox(0f, 6.2f, -10.5f, 26f, 12.4f, 0.8f, 0.08f, 0.085f, 0.11f)
        for (i in -3..3) {
            addBox(i * 3.4f, 6.2f, -9.9f, 0.32f, 12.0f, 0.35f, 0.88f, 0.70f, 0.22f)
        }
        // Marble & brass columns flanking stage
        for (sx in listOf(-7.5f, 7.5f)) {
            for (sz in listOf(-5.5f, 1.5f)) {
                addCylinder(sx, 5.5f, sz, 0.72f, 0.66f, 11f, 10, 0.11f, 0.12f, 0.15f)
                addCylinder(sx, 0.55f, sz, 0.88f, 0.82f, 1.1f, 10, 0.90f, 0.72f, 0.24f)
                addCylinder(sx, 10.6f, sz, 0.82f, 0.92f, 0.8f, 10, 0.90f, 0.72f, 0.24f)
            }
        }
        // Gavel sound block
        addCylinder(2.6f, 0.70f, 2.2f, 0.55f, 0.55f, 0.18f, 12, 0.28f, 0.16f, 0.09f)
    }.build()

    private fun buildRoyalCrown(): Mesh = MeshBuilder().apply {
        val gR = 0.96f; val gG = 0.78f; val gB = 0.22f
        addCylinder(0f, 0.22f, 0f, 0.56f, 0.68f, 0.44f, 16, gR, gG, gB)
        addEllipsoid(0f, 0.38f, 0f, 0.52f, 0.36f, 0.52f, 8, 12, 0.62f, 0.08f, 0.12f)
        for (i in 0 until 8) {
            val a = i * 45f
            val x = Math3D.sinD(a) * 0.62f
            val z = Math3D.cosD(a) * 0.62f
            addTaperedBox(x, 0.60f, z, 0.18f, 0.12f, 0.04f, 0.04f, 0.42f, gR, gG, gB)
            addEllipsoid(x, 0.84f, z, 0.07f, 0.07f, 0.07f, 5, 6, 0.92f, 0.96f, 1.0f)
        }
        // Center ruby & diamond orb
        addEllipsoid(0f, 0.78f, 0f, 0.16f, 0.16f, 0.16f, 6, 8, 0.96f, 0.98f, 1.0f)
    }.build()

    private fun buildDiamondDisplay(): Mesh = MeshBuilder().apply {
        addTaperedBox(0f, 0.55f, 0f, 0.05f, 0.05f, 0.56f, 0.56f, 0.56f, 0.78f, 0.94f, 1.0f)
        addTaperedBox(0f, 0.94f, 0f, 0.56f, 0.56f, 0.34f, 0.34f, 0.22f, 0.92f, 0.98f, 1.0f)
    }.build()

    private fun buildGarageStage(): Mesh = MeshBuilder().apply {
        // Dark obsidian showroom floor
        addBox(0f, -0.06f, 0f, 32f, 0.12f, 32f, 0.07f, 0.08f, 0.10f)
        // Rotating gold-rimmed vehicle turntable
        addCylinder(0f, 0.12f, 0f, 4.4f, 4.3f, 0.24f, 32, 0.12f, 0.13f, 0.16f)
        addTorusArc(0f, 0.25f, 0f, 4.32f, 0.08f, 0f, 360f, 32, 0.95f, 0.78f, 0.24f)
        // Showroom architectural gold arches
        addBox(0f, 4.5f, -8.5f, 22f, 9f, 0.5f, 0.09f, 0.10f, 0.14f)
        addBox(-9.5f, 4.5f, -2f, 0.5f, 9f, 14f, 0.08f, 0.09f, 0.13f)
        addBox(9.5f, 4.5f, -2f, 0.5f, 9f, 14f, 0.08f, 0.09f, 0.13f)
        addBox(0f, 6.2f, -8.2f, 14f, 0.18f, 0.16f, 0.94f, 0.76f, 0.26f)
    }.build()

    fun drawCity(
        shader: ShaderProgram,
        vp: FloatArray,
        env: LightingManager.EnvLight,
        quality: GraphicsQuality,
        timeSec: Float,
        focusX: Float,
        focusZ: Float,
    ) {
        Math3D.setTransform(mModel, 0f, 0f, 0f)
        roadMesh.draw(shader, mModel, vp, mMvp, specPower = 36f, specStrength = env.wetAsphaltSpec, rimStrength = 0.06f)
        sidewalkMesh.draw(shader, mModel, vp, mMvp, specPower = 18f, specStrength = env.wetAsphaltSpec * 0.45f)

        if (env.showRain) {
            puddleMesh.draw(shader, mModel, vp, mMvp, specPower = 96f, specStrength = 0.98f, rimStrength = 0.45f, alpha = 0.78f)
        }

        // Grand Royal Palace at end of boulevard
        Math3D.setTransform(mModel, 0f, 0f, -152f)
        palaceMesh.draw(shader, mModel, vp, mMvp, specPower = 48f, specStrength = 0.52f, rimStrength = 0.35f)

        val maxDist = when (quality) {
            GraphicsQuality.LOW -> 115f
            GraphicsQuality.MEDIUM -> 165f
            GraphicsQuality.HIGH -> 230f
        }

        // Skyscrapers with glowing windows
        for (b in buildings) {
            if (Math3D.distXZ(focusX, focusZ, b.x, b.z) > maxDist) continue
            Math3D.setTransform(mModel, b.x, 0f, b.z, sx = b.w, sy = b.h, sz = b.d)
            towerMesh.draw(shader, mModel, vp, mMvp, tintR = b.r, tintG = b.g, tintB = b.b, specPower = 60f, specStrength = 0.55f, rimStrength = 0.25f)
            towerWindowsMesh.draw(
                shader, mModel, vp, mMvp,
                emissive = env.windowEmissive, specStrength = 0f, rimStrength = 0f,
            )
        }

        // Streetlights
        for ((lx, lz) in lampPositions) {
            if (Math3D.distXZ(focusX, focusZ, lx, lz) > maxDist * 0.8f) continue
            val yaw = if (lx > 0) 180f else 0f
            Math3D.setTransform(mModel, lx, 0f, lz, ry = yaw)
            lampPoleMesh.draw(shader, mModel, vp, mMvp, specPower = 42f, specStrength = 0.4f)
            lampGlowMesh.draw(shader, mModel, vp, mMvp, emissive = env.lampEmissive, specStrength = 0f, rimStrength = 0f)
        }

        // Roadside trees
        if (quality != GraphicsQuality.LOW) {
            for ((tx, tz) in treePositions) {
                if (Math3D.distXZ(focusX, focusZ, tx, tz) > maxDist * 0.65f) continue
                Math3D.setTransform(mModel, tx, 0f, tz)
                treeMesh.draw(shader, mModel, vp, mMvp, specPower = 8f, specStrength = 0.08f, rimStrength = 0.14f)
            }
        }
    }

    fun drawRain(shader: ShaderProgram, vp: FloatArray, focusX: Float, focusZ: Float, timeSec: Float, count: Int) {
        for (i in 0 until count.coerceAtMost(200)) {
            val rx = focusX + rainSeeds[i * 3]
            val ry = ((rainSeeds[i * 3 + 1] - timeSec * 22f) % 18f + 18f) % 18f
            val rz = focusZ + rainSeeds[i * 3 + 2]
            Math3D.setTransform(mModel, rx, ry, rz, rx = 8f)
            rainDropMesh.draw(shader, mModel, vp, mMvp, emissive = 0.9f, specStrength = 0f, rimStrength = 0f, alpha = 0.42f)
        }
    }

    fun drawCheckpoint(shader: ShaderProgram, vp: FloatArray, x: Float, z: Float, timeSec: Float) {
        Math3D.setTransform(mModel, x, 0.2f + sin(timeSec * 3f) * 0.18f, z, ry = timeSec * 65f)
        checkpointRingMesh.draw(shader, mModel, vp, mMvp, emissive = 0.85f, specStrength = 0.5f, rimStrength = 0.4f)
    }

    fun drawClue(shader: ShaderProgram, vp: FloatArray, x: Float, z: Float, timeSec: Float) {
        Math3D.setTransform(mModel, x, 0.4f + sin(timeSec * 3.5f) * 0.2f, z, ry = timeSec * 90f)
        clueCrateMesh.draw(shader, mModel, vp, mMvp, emissive = 0.55f, specPower = 60f, specStrength = 0.7f)
    }

    fun drawParticle(shader: ShaderProgram, vp: FloatArray, x: Float, y: Float, z: Float, size: Float, r: Float, g: Float, b: Float, alpha: Float) {
        Math3D.setTransform(mModel, x, y, z, sx = size, sy = size, sz = size)
        sparkMesh.draw(shader, mModel, vp, mMvp, tintR = r, tintG = g, tintB = b, emissive = 0.95f, specStrength = 0f, rimStrength = 0f, alpha = alpha)
    }

    fun drawAuctionHall(shader: ShaderProgram, vp: FloatArray, lot: AuctionLot, timeSec: Float, gavelAnim: Float) {
        Math3D.setTransform(mModel, 0f, 0f, 0f)
        auctionHallMesh.draw(shader, mModel, vp, mMvp, specPower = 54f, specStrength = 0.52f, rimStrength = 0.3f)

        // Rotating spotlight trophy on center pedestal
        Math3D.setTransform(mModel, 0f, 2.15f + sin(timeSec * 2f) * 0.08f, 0f, ry = timeSec * 38f, sx = 1.15f, sy = 1.15f, sz = 1.15f)
        if (lot.modelKind == 1) {
            diamondMesh.draw(shader, mModel, vp, mMvp, emissive = 0.5f, specPower = 110f, specStrength = 1.0f, rimStrength = 0.7f)
        } else {
            crownMesh.draw(shader, mModel, vp, mMvp, emissive = 0.32f, specPower = 90f, specStrength = 0.95f, rimStrength = 0.6f)
        }

        // Animated auction gavel slamming down on SOLD / final countdown
        val slamAngle = -55f * (1f - gavelAnim) + 12f * gavelAnim
        Math3D.setTransform(mModel, 2.6f, 1.05f, 1.35f, rx = slamAngle)
        gavelMesh.draw(shader, mModel, vp, mMvp, specPower = 60f, specStrength = 0.6f)
    }

    fun drawGarageShowroom(shader: ShaderProgram, vp: FloatArray) {
        Math3D.setTransform(mModel, 0f, 0f, 0f)
        garageStageMesh.draw(shader, mModel, vp, mMvp, specPower = 64f, specStrength = 0.55f, rimStrength = 0.32f)
    }
}
