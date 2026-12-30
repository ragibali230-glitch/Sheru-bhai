package com.example.engine

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.audio.AudioManager
import com.example.data.AuctionLot
import com.example.data.CarPaint
import com.example.data.CarUpgradeState
import com.example.data.DialogueLine
import com.example.data.GraphicsQuality
import com.example.data.HudSnapshot
import com.example.data.LightingPreset
import com.example.data.MissionResult
import com.example.data.MissionSpec
import com.example.data.MissionType
import com.example.data.SceneMode
import com.example.data.SheruCostume
import com.example.data.StoryData
import com.example.data.UpgradeStat
import com.example.data.VehicleSpec
import com.example.data.VillainType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Decoupled fixed-timestep 3D simulation & render coordinator.
 * Runs exclusively on the GL thread with delta clamping so React/Compose never rerenders inside the loop.
 */
class GameEngine(
    val input: InputManager,
    val audio: AudioManager,
) {
    private val shader = ShaderProgram()
    private val lighting = LightingManager()
    private val characters = CharacterRenderer()
    private val vehicles = VehicleRenderer()
    private val world = WorldRenderer()
    val auction = AuctionEngine(audio)

    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    @Volatile var sceneMode: SceneMode = SceneMode.MENU_SHOWCASE
    @Volatile var lightingPreset: LightingPreset = LightingPreset.DAYLIGHT
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM
    @Volatile var cameraShakeEnabled: Boolean = true
    @Volatile var paused: Boolean = false
    @Volatile var sunglassesOn: Boolean = true

    // Garage & showcase configuration
    @Volatile var showcaseVehicle: VehicleSpec = StoryData.vehicles.first()
    @Volatile var showcasePaint: CarPaint = CarPaint.ROYAL_BLACK
    @Volatile var showcaseCostume: SheruCostume = SheruCostume.DEFAULT

    private var activeMission: MissionSpec? = null
    private var activeCarUpgrade: CarUpgradeState = CarUpgradeState()
    private var onMissionComplete: ((MissionResult) -> Unit)? = null
    private var missionEnded = false

    // Fixed simulation & render timing
    private var simTime = 0f
    private var lastFrameNs = 0L
    private var accumulator = 0f
    private var hudPushTimer = 0f
    private var fpsAccum = 0
    private var fpsTimer = 0f
    private var fpsEstimate = 60

    // Player action state
    private var playerX = 0f
    private var playerZ = 8f
    private var playerYaw = 180f
    private var playerHp = 100f
    private var playerMaxHp = 100f
    private var walkPhase = 0f
    private var speedRatio = 0f
    private var ammo = 12
    private val maxAmmo = 12
    private var reloading = false
    private var reloadTimer = 0f
    private var fireCooldown = 0f
    private var dodgeTimer = 0f
    private var comboCount = 0
    private var victoryPose = false

    // Vehicle driving state
    private var carX = 0f
    private var carZ = 30f
    private var carYaw = 180f
    private var carSpeed = 0f
    private var carSteerDeg = 0f
    private var carWheelSpin = 0f
    private var carPitch = 0f
    private var carRoll = 0f
    private var nitro = 100f
    private var engineSoundTimer = 0f
    private var hornTimer = 0f
    private var drifting = false

    // Camera state
    private var camX = 0f
    private var camY = 3.2f
    private var camZ = 14f
    private var lookX = 0f
    private var lookY = 1.6f
    private var lookZ = 0f
    private var camPreset = 0 // 0=Follow, 1=Heroic Low, 2=Tactical High
    private var camShake = 0f
    private var userOrbitDeg = 0f

    private var missionTimer = 120f
    private var missionElapsed = 0f
    private var activeDialogue: DialogueLine? = null
    private var dialogueTimer = 0f

    // Entities
    private class EnemyEntity(
        var x: Float,
        var z: Float,
        var yaw: Float,
        var hp: Float,
        val maxHp: Float,
        val isBoss: Boolean,
        val villain: VillainType?,
        var walkPhase: Float = 0f,
        var hitFlash: Float = 0f,
        var attackCooldown: Float = 1.4f,
        var alive: Boolean = true,
    )

    private class Particle(
        var x: Float, var y: Float, var z: Float,
        var vx: Float, var vy: Float, var vz: Float,
        var size: Float, var life: Float, var maxLife: Float,
        var r: Float, var g: Float, var b: Float,
    )

    private val enemies = ArrayList<EnemyEntity>()
    private val clues = ArrayList<Pair<Float, Float>>()
    private val checkpoints = ArrayList<Pair<Float, Float>>()
    private var cluesTotal = 0
    private var checkpointsTotal = 0
    private var princePos: Pair<Float, Float>? = null
    private var rescuedPrince = false
    private val particles = ArrayList<Particle>()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private var glReady = false

    fun onSurfaceCreated() {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        shader.compile()
        characters.init()
        vehicles.init()
        world.init()
        glReady = true
        lastFrameNs = System.nanoTime()
    }

    fun onSurfaceChanged(width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = if (height > 0) width.toFloat() / height.toFloat() else 16f / 9f
        Matrix.perspectiveM(projMatrix, 0, 52f, aspect, 0.25f, 340f)
    }

    fun enterMenuShowcase() {
        auction.close()
        activeMission = null
        sceneMode = SceneMode.MENU_SHOWCASE
        paused = false
        victoryPose = false
        activeDialogue = null
        userOrbitDeg = 0f
        enemies.clear()
        clues.clear()
        checkpoints.clear()
        particles.clear()
        pushHudSnapshot()
    }

    fun enterGarageShowroom() {
        auction.close()
        sceneMode = SceneMode.GARAGE_SHOWROOM
        paused = false
        userOrbitDeg = 28f
        pushHudSnapshot()
    }

    fun startMission(
        mission: MissionSpec,
        vehicleSpec: VehicleSpec,
        carUpgrade: CarUpgradeState,
        walletProvider: () -> Long,
        onComplete: (MissionResult) -> Unit,
    ) {
        input.clearAll()
        paused = false
        missionEnded = false
        victoryPose = false
        activeMission = mission
        showcaseVehicle = vehicleSpec
        showcasePaint = carUpgrade.paint
        activeCarUpgrade = carUpgrade
        showcaseCostume = mission.costume
        lightingPreset = mission.lighting
        onMissionComplete = onComplete
        missionTimer = mission.timeLimitSec.toFloat()
        missionElapsed = 0f
        comboCount = 0
        enemies.clear()
        clues.clear()
        checkpoints.clear()
        particles.clear()
        princePos = null
        rescuedPrince = false

        showDialogue(mission.introDialogue, 4.5f)
        sunglassesOn = !mission.introDialogue.removeSunglasses

        when (mission.type) {
            MissionType.AUCTION_WAR -> {
                sceneMode = SceneMode.AUCTION_HALL
                val lot = StoryData.findLot(mission.auctionLotId)
                auction.start(lot, walletProvider) { won, paidCrore, finishedLot ->
                    handleAuctionFinished(mission, won, paidCrore, finishedLot)
                }
            }
            MissionType.LUXURY_DRIVING -> {
                auction.close()
                sceneMode = SceneMode.CITY_DRIVING
                carX = 0f; carZ = 80f; carYaw = 180f; carSpeed = 0f
                nitro = 100f; carSteerDeg = 0f; carPitch = 0f; carRoll = 0f
                checkpointsTotal = mission.checkpointCount.coerceAtLeast(4)
                for (i in 1..checkpointsTotal) {
                    val cz = 60f - i * 24f
                    val laneX = when (i % 3) {
                        0 -> 0f
                        1 -> -4.2f
                        else -> 4.2f
                    }
                    checkpoints.add(laneX to cz)
                }
                audio.playRoyalBass()
            }
            MissionType.RESCUE_ACTION, MissionType.BOSS_BATTLE -> {
                auction.close()
                sceneMode = SceneMode.CITY_ACTION
                playerX = 0f; playerZ = 16f; playerYaw = 180f
                playerMaxHp = 100f + (mission.chapter - 1) * 15f
                playerHp = playerMaxHp
                ammo = maxAmmo; reloading = false; dodgeTimer = 0f
                val totalGuards = mission.enemyCount.coerceAtLeast(3)
                for (i in 0 until totalGuards) {
                    val ex = ((i % 3) - 1) * 5.4f + (Random.nextFloat() - 0.5f) * 1.4f
                    val ez = -2f - (i / 3) * 12f
                    val hp = 60f + mission.chapter * 14f
                    enemies.add(EnemyEntity(ex, ez, 0f, hp, hp, isBoss = false, villain = null))
                }
                mission.bossType?.let { bType ->
                    val bHp = 260f + mission.chapter * 85f
                    enemies.add(EnemyEntity(0f, -26f, 0f, bHp, bHp, isBoss = true, villain = bType))
                }
                cluesTotal = mission.clueCount
                for (i in 0 until cluesTotal) {
                    clues.add(((i - cluesTotal / 2f) * 6.5f).coerceIn(-7.5f, 7.5f) to (-8f - i * 9f))
                }
                if (mission.hasRescueObjective) {
                    princePos = 0f to -34f
                }
                audio.playRoyalBass()
            }
        }
        pushHudSnapshot()
    }

    fun startFreeAuction(
        lot: AuctionLot,
        walletProvider: () -> Long,
        onComplete: (won: Boolean, paidCrore: Long, lot: AuctionLot) -> Unit,
    ) {
        activeMission = null
        sceneMode = SceneMode.AUCTION_HALL
        showcaseCostume = SheruCostume.ROYAL_AUCTION
        sunglassesOn = true
        paused = false
        auction.start(lot, walletProvider, onComplete)
        pushHudSnapshot()
    }

    private fun handleAuctionFinished(mission: MissionSpec, won: Boolean, paidCrore: Long, lot: AuctionLot) {
        if (missionEnded) return
        missionEnded = true
        val elapsed = missionElapsed.toInt().coerceAtLeast(1)
        val stars = if (won) 3 else 1
        showDialogue(mission.victoryDialogue, 4.0f)
        val result = if (won) {
            MissionResult(
                mission = mission,
                victory = true,
                stars = stars,
                earnedCrore = (mission.rewardCrore - paidCrore).coerceAtLeast(mission.rewardCrore / 2),
                earnedRep = mission.rewardRep,
                elapsedSec = elapsed,
                headline = "SOLD TO SHERU BHAI!",
                subtitle = "Won ${lot.title} — paid ${com.example.data.Currency.format(paidCrore)}",
            )
        } else {
            // Story never permanently blocks on auction loss: leads to recovery path
            MissionResult(
                mission = mission,
                victory = false,
                stars = 0,
                earnedCrore = mission.rewardCrore / 5,
                earnedRep = mission.rewardRep / 3,
                elapsedSec = elapsed,
                headline = "OUTBID — RECOVERY PATH",
                subtitle = "Rivals seized ${lot.title}. Retry the auction or reclaim it in combat!",
                triggersRecoveryNote = true,
            )
        }
        onMissionComplete?.invoke(result)
    }

    fun showDialogue(line: DialogueLine, durationSec: Float = 4.2f) {
        activeDialogue = line
        dialogueTimer = durationSec
        audio.speakDialogue(line.hindiText)
    }

    fun triggerHorn() {
        hornTimer = 0.45f
        audio.playHorn()
    }

    fun onDrawFrame() {
        if (!glReady) return
        val now = System.nanoTime()
        val rawDt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNs = now

        fpsAccum++
        fpsTimer += rawDt
        if (fpsTimer >= 0.75f) {
            fpsEstimate = (fpsAccum / fpsTimer).toInt().coerceIn(15, 60)
            fpsAccum = 0
            fpsTimer = 0f
        }

        // Fixed timestep update (60Hz)
        val fixedStep = 1f / 60f
        accumulator += rawDt
        var steps = 0
        while (accumulator >= fixedStep && steps < 4) {
            stepSimulation(fixedStep)
            accumulator -= fixedStep
            steps++
        }

        renderScene()

        hudPushTimer += rawDt
        if (hudPushTimer >= 0.08f) {
            hudPushTimer = 0f
            pushHudSnapshot()
        }
    }

    private fun stepSimulation(dt: Float) {
        simTime += dt
        userOrbitDeg += input.consumeOrbitDelta()

        if (dialogueTimer > 0f) {
            dialogueTimer -= dt
            if (dialogueTimer <= 0f) activeDialogue = null
        }

        if (paused) return

        camShake = Math3D.damp(camShake, 0f, 10f, dt)
        if (input.consumeCameraCycle()) {
            camPreset = (camPreset + 1) % 3
        }

        if (sceneMode == SceneMode.AUCTION_HALL) {
            auction.update(dt)
            missionElapsed += dt
            updateParticles(dt)
            return
        }

        if (sceneMode == SceneMode.MENU_SHOWCASE || sceneMode == SceneMode.GARAGE_SHOWROOM) {
            if (sceneMode == SceneMode.GARAGE_SHOWROOM) {
                userOrbitDeg += dt * 16f
            } else {
                userOrbitDeg += dt * 8f
            }
            return
        }

        if (activeMission != null && !missionEnded) {
            missionElapsed += dt
            missionTimer -= dt
            if (missionTimer <= 0f) {
                finishMission(victory = false, headline = "TIME EXPIRED", subtitle = "The rivals slipped away. Try again!")
                return
            }
        }

        when (sceneMode) {
            SceneMode.CITY_ACTION -> stepAction(dt)
            SceneMode.CITY_DRIVING -> stepDriving(dt)
            else -> {}
        }
        updateParticles(dt)
    }

    private fun stepAction(dt: Float) {
        // Movement from multitouch joystick
        val jx = input.joyX
        val jy = input.joyY
        val mag = sqrt(jx * jx + jy * jy).coerceAtMost(1f)
        val moveSpeed = if (input.running) 10.2f else 6.4f
        val boost = if (dodgeTimer > 0f) { dodgeTimer -= dt; 1.85f } else 1f

        if (input.consumeDodge() && dodgeTimer <= 0f) {
            dodgeTimer = 0.28f
            spawnSparks(playerX, 0.2f, playerZ, 6, 0.96f, 0.85f, 0.42f)
            audio.playClick()
        }

        if (mag > 0.08f) {
            // World-space movement (up joystick pushes -Z toward palace)
            val vx = jx * moveSpeed * boost
            val vz = jy * moveSpeed * boost
            playerX = (playerX + vx * dt).coerceIn(-8.8f, 8.8f)
            playerZ = (playerZ + vz * dt).coerceIn(-46f, 28f)
            val targetYaw = atan2(vx, vz) * Math3D.RAD_TO_DEG
            playerYaw = Math3D.dampAngleDeg(playerYaw, targetYaw, 14f, dt)
            speedRatio = mag * if (input.running) 1.3f else 0.9f
            walkPhase += dt * (if (input.running) 14f else 9.5f) * mag
        } else {
            speedRatio = Math3D.damp(speedRatio, 0f, 10f, dt)
        }

        // Reload logic
        if (input.consumeReload() && !reloading && ammo < maxAmmo) {
            reloading = true
            reloadTimer = 1.0f
            audio.playClick()
        }
        if (reloading) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) {
                reloading = false
                ammo = maxAmmo
            }
        }

        // Stylized firing (no blood/gore — golden muzzle flash & sparks)
        fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
        if (input.firing && !reloading && fireCooldown <= 0f) {
            if (ammo > 0) {
                ammo--
                fireCooldown = 0.20f
                firePlayerShot()
                if (ammo == 0) {
                    reloading = true
                    reloadTimer = 1.05f
                }
            }
        }

        // Collect clues
        val iter = clues.iterator()
        while (iter.hasNext()) {
            val (cx, cz) = iter.next()
            if (Math3D.distXZ(playerX, playerZ, cx, cz) < 2.2f) {
                iter.remove()
                audio.playPickup()
                spawnSparks(cx, 0.9f, cz, 12, 1f, 0.84f, 0.25f)
            }
        }

        // Rescue young white lion prince when close (or interact)
        val pPos = princePos
        if (pPos != null && !rescuedPrince && Math3D.distXZ(playerX, playerZ, pPos.first, pPos.second) < 3.4f) {
            val aliveCount = enemies.count { it.alive }
            if (aliveCount == 0 || input.consumeInteract()) {
                rescuedPrince = true
                audio.playVictoryFanfare()
                spawnSparks(pPos.first, 1.4f, pPos.second, 18, 1f, 0.90f, 0.45f)
                showDialogue(
                    DialogueLine("Sheru Bhai", "अब कोई डर नहीं बेटा, पापा तुम्हारे साथ हैं।", "Do not fear my son—Father is right beside you.", removeSunglasses = true),
                    4.0f,
                )
            }
        }

        // Enemy AI
        var aliveEnemies = 0
        for (e in enemies) {
            if (!e.alive) continue
            aliveEnemies++
            e.hitFlash = (e.hitFlash - dt * 5f).coerceAtLeast(0f)
            val dist = Math3D.distXZ(e.x, e.z, playerX, playerZ)
            val dx = playerX - e.x
            val dz = playerZ - e.z
            val desiredYaw = atan2(dx, dz) * Math3D.RAD_TO_DEG
            e.yaw = Math3D.dampAngleDeg(e.yaw, desiredYaw, 6f, dt)

            val desiredRange = if (e.isBoss) 7.5f else 5.8f
            if (dist > desiredRange && dist < 38f) {
                val spd = if (e.isBoss) 3.4f else 2.8f
                val nx = dx / dist
                val nz = dz / dist
                e.x = (e.x + nx * spd * dt).coerceIn(-8.6f, 8.6f)
                e.z = (e.z + nz * spd * dt).coerceIn(-44f, 26f)
                e.walkPhase += dt * 8f
            }

            e.attackCooldown -= dt
            if (dist < 14f && e.attackCooldown <= 0f) {
                e.attackCooldown = if (e.isBoss) 1.35f else 2.0f
                val dmg = if (dodgeTimer > 0f) 0f else if (e.isBoss) 9f else 5f
                if (dmg > 0f) {
                    playerHp = (playerHp - dmg).coerceAtLeast(0f)
                    if (cameraShakeEnabled) camShake = 0.25f
                    spawnSparks(playerX, 1.3f, playerZ, 5, 0.96f, 0.36f, 0.32f)
                    audio.playImpact()
                }
                if (playerHp <= 0f && !missionEnded) {
                    finishMission(victory = false, headline = "MISSION FAILED", subtitle = "Sheru Bhai needs to regroup. Retry!")
                    return
                }
            }
        }

        // Check mission victory
        if (activeMission != null && !missionEnded) {
            val needPrince = princePos != null
            val done = aliveEnemies == 0 && clues.isEmpty() && (!needPrince || rescuedPrince)
            if (done) {
                victoryPose = true
                sunglassesOn = !(activeMission?.victoryDialogue?.removeSunglasses ?: false)
                finishMission(victory = true, headline = "MISSION ACCOMPLISHED", subtitle = "Empire reputation surged!")
            }
        }
    }

    private fun firePlayerShot() {
        audio.playShot()
        if (cameraShakeEnabled) camShake = 0.14f

        // Auto-aim slight snap toward nearest enemy in front
        var bestEnemy: EnemyEntity? = null
        var bestDist = 26f
        val fwdX = Math3D.sinD(playerYaw)
        val fwdZ = Math3D.cosD(playerYaw)
        for (e in enemies) {
            if (!e.alive) continue
            val dx = e.x - playerX
            val dz = e.z - playerZ
            val d = sqrt(dx * dx + dz * dz)
            if (d < bestDist) {
                val dot = (dx * fwdX + dz * fwdZ) / d.coerceAtLeast(0.01f)
                if (dot > 0.35f || d < 5f) {
                    bestDist = d
                    bestEnemy = e
                }
            }
        }

        val muzzleX = playerX + fwdX * 0.8f
        val muzzleZ = playerZ + fwdZ * 0.8f
        spawnSparks(muzzleX, 1.38f, muzzleZ, 4, 1.0f, 0.88f, 0.32f)

        if (bestEnemy != null) {
            val dmg = 26f
            bestEnemy.hp -= dmg
            bestEnemy.hitFlash = 1f
            spawnSparks(bestEnemy.x, 1.35f, bestEnemy.z, 9, 1.0f, 0.78f, 0.25f)
            audio.playImpact()
            if (bestEnemy.hp <= 0f) {
                bestEnemy.alive = false
                comboCount++
                spawnSparks(bestEnemy.x, 1.1f, bestEnemy.z, 18, 0.98f, 0.96f, 0.90f)
                audio.playPickup()
            }
        }
    }

    private fun stepDriving(dt: Float) {
        val spec = showcaseVehicle
        val upg = activeCarUpgrade
        val maxSpeed = spec.baseSpeed + upg.levelOf(UpgradeStat.TOP_SPEED) * 3.8f
        val accel = spec.baseAccel + upg.levelOf(UpgradeStat.ACCELERATION) * 2.2f + upg.levelOf(UpgradeStat.ENGINE) * 1.4f
        val grip = spec.baseHandling + upg.levelOf(UpgradeStat.TIRES) * 0.28f
        val brakeForce = 28f + upg.levelOf(UpgradeStat.BRAKES) * 3.5f
        val nitroCap = 100f

        fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
        if (input.firing && fireCooldown <= 0f) {
            fireCooldown = 0.22f
            val fwdX = Math3D.sinD(carYaw)
            val fwdZ = Math3D.cosD(carYaw)
            spawnSparks(carX + fwdX * 2.5f, 1.1f, carZ + fwdZ * 2.5f, 6, 1f, 0.86f, 0.28f)
            audio.playShot()
            if (cameraShakeEnabled) camShake = 0.12f
        }

        val nitroActive = input.nitro && nitro > 2f && input.gas
        if (nitroActive) {
            nitro = (nitro - dt * (26f - upg.levelOf(UpgradeStat.NITRO) * 2.4f)).coerceAtLeast(0f)
        } else {
            nitro = (nitro + dt * 11f).coerceAtMost(nitroCap)
        }

        val targetMax = if (nitroActive) maxSpeed * 1.35f else maxSpeed
        when {
            input.gas -> carSpeed += accel * (if (nitroActive) 1.55f else 1f) * dt
            input.brake -> carSpeed -= brakeForce * dt
            else -> carSpeed = Math3D.damp(carSpeed, 0f, 1.5f, dt)
        }
        if (input.handbrake) {
            carSpeed = Math3D.damp(carSpeed, 0f, 3.8f, dt)
        }
        carSpeed = carSpeed.coerceIn(-12f, targetMax)

        val steerInput = (if (input.steerLeft) 1f else 0f) - (if (input.steerRight) 1f else 0f)
        carSteerDeg = Math3D.damp(carSteerDeg, steerInput * 28f, 10f, dt)

        drifting = input.handbrake && kotlin.math.abs(steerInput) > 0.1f && kotlin.math.abs(carSpeed) > 10f
        if (kotlin.math.abs(carSpeed) > 0.5f) {
            val speedFactor = Math3D.clamp(kotlin.math.abs(carSpeed) / 14f, 0.2f, 1.0f)
            val reverseSign = if (carSpeed >= 0f) 1f else -1f
            val turnRate = (38f + grip * 12f) * (if (drifting) 1.45f else 1f)
            carYaw += steerInput * turnRate * speedFactor * reverseSign * dt
        }

        val fwdX = Math3D.sinD(carYaw)
        val fwdZ = Math3D.cosD(carYaw)
        carX += fwdX * carSpeed * dt
        carZ += fwdZ * carSpeed * dt

        // Road guard curbs with gentle bounce
        if (carX < -8.2f) {
            carX = -8.2f
            carSpeed *= 0.85f
            if (cameraShakeEnabled) camShake = 0.2f
            spawnSparks(carX - 0.8f, 0.4f, carZ, 5, 1f, 0.78f, 0.25f)
        } else if (carX > 8.2f) {
            carX = 8.2f
            carSpeed *= 0.85f
            if (cameraShakeEnabled) camShake = 0.2f
            spawnSparks(carX + 0.8f, 0.4f, carZ, 5, 1f, 0.78f, 0.25f)
        }
        carZ = carZ.coerceIn(-185f, 110f)

        carWheelSpin += carSpeed * 115f * dt
        carPitch = Math3D.damp(carPitch, if (input.brake) 2.5f else if (input.gas) -2.0f else 0f, 7f, dt)
        carRoll = Math3D.damp(carRoll, steerInput * (if (drifting) 5.5f else 2.8f) * (carSpeed / maxSpeed).coerceIn(-1f, 1f), 7f, dt)

        if (drifting) {
            spawnSparks(carX - fwdX * 2.2f, 0.15f, carZ - fwdZ * 2.2f, 2, 0.86f, 0.86f, 0.90f)
        }
        if (nitroActive) {
            spawnSparks(carX - fwdX * 2.8f, 0.4f, carZ - fwdZ * 2.8f, 2, 0.35f, 0.85f, 1f)
        }

        // Audio cadence
        engineSoundTimer -= dt
        if (engineSoundTimer <= 0f) {
            engineSoundTimer = if (nitroActive) 0.10f else 0.14f
            if (kotlin.math.abs(carSpeed) > 2f) {
                audio.playEnginePulse(kotlin.math.abs(carSpeed) / maxSpeed, nitroActive)
            }
            if (drifting) audio.playTireScreech()
        }
        if (input.horn && hornTimer <= 0f) {
            triggerHorn()
        }
        if (hornTimer > 0f) hornTimer -= dt

        // Checkpoints
        if (checkpoints.isNotEmpty()) {
            val next = checkpoints.first()
            if (Math3D.distXZ(carX, carZ, next.first, next.second) < 5.6f) {
                checkpoints.removeAt(0)
                audio.playCheckpoint()
                spawnSparks(next.first, 1.4f, next.second, 14, 1f, 0.84f, 0.25f)
                if (checkpoints.isEmpty() && !missionEnded) {
                    finishMission(victory = true, headline = "ROYAL FINISH!", subtitle = "Owned every checkpoint on the boulevard!")
                }
            }
        }
    }

    private fun finishMission(victory: Boolean, headline: String, subtitle: String) {
        if (missionEnded) return
        missionEnded = true
        val m = activeMission ?: return
        val elapsed = missionElapsed.toInt().coerceAtLeast(1)
        val stars = if (!victory) 0 else when {
            missionTimer > m.timeLimitSec * 0.40f && playerHp > playerMaxHp * 0.5f -> 3
            missionTimer > m.timeLimitSec * 0.15f -> 2
            else -> 1
        }
        if (victory) {
            audio.playVictoryFanfare()
            showDialogue(m.victoryDialogue, 4.0f)
        } else {
            audio.playRoyalBass()
        }
        onMissionComplete?.invoke(
            MissionResult(
                mission = m,
                victory = victory,
                stars = stars,
                earnedCrore = if (victory) m.rewardCrore else 0L,
                earnedRep = if (victory) m.rewardRep else 25,
                elapsedSec = elapsed,
                headline = headline,
                subtitle = subtitle,
            ),
        )
    }

    private fun spawnSparks(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        for (i in 0 until count) {
            if (particles.size > 110) particles.removeAt(0)
            particles.add(
                Particle(
                    x = x, y = y, z = z,
                    vx = (Random.nextFloat() - 0.5f) * 6.5f,
                    vy = 1.5f + Random.nextFloat() * 4.2f,
                    vz = (Random.nextFloat() - 0.5f) * 6.5f,
                    size = 0.12f + Random.nextFloat() * 0.18f,
                    life = 0.35f + Random.nextFloat() * 0.35f,
                    maxLife = 0.7f,
                    r = r, g = g, b = b,
                ),
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) {
                it.remove()
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            p.vy -= 9.5f * dt
        }
    }

    private fun updateCamera() {
        val shakeX = if (camShake > 0.01f) (Random.nextFloat() - 0.5f) * camShake else 0f
        val shakeY = if (camShake > 0.01f) (Random.nextFloat() - 0.5f) * camShake else 0f

        when (sceneMode) {
            SceneMode.MENU_SHOWCASE -> {
                val r = 5.4f
                val ang = userOrbitDeg * Math3D.DEG_TO_RAD
                camX = sin(ang) * r
                camY = 2.05f
                camZ = cos(ang) * r + 0.6f
                lookX = 0f; lookY = 1.45f; lookZ = -0.3f
            }
            SceneMode.GARAGE_SHOWROOM -> {
                val r = 7.2f
                val ang = userOrbitDeg * Math3D.DEG_TO_RAD
                camX = sin(ang) * r
                camY = 2.45f
                camZ = cos(ang) * r
                lookX = 0f; lookY = 0.95f; lookZ = 0f
            }
            SceneMode.AUCTION_HALL -> {
                camX = sin(simTime * 0.25f) * 3.8f
                camY = 3.9f
                camZ = 9.2f
                lookX = 0f; lookY = 2.0f; lookZ = 0f
            }
            SceneMode.CITY_DRIVING -> {
                val dist = if (camPreset == 2) 12.2f else if (camPreset == 1) 6.6f else 8.6f
                val height = if (camPreset == 2) 6.4f else if (camPreset == 1) 2.2f else 3.6f
                val targetCamX = carX - Math3D.sinD(carYaw) * dist
                val targetCamZ = carZ - Math3D.cosD(carYaw) * dist
                camX = Math3D.damp(camX, targetCamX, 8f, 1f / 60f)
                camY = Math3D.damp(camY, height, 8f, 1f / 60f)
                camZ = Math3D.damp(camZ, targetCamZ, 8f, 1f / 60f)
                lookX = carX + Math3D.sinD(carYaw) * 4f
                lookY = 1.15f
                lookZ = carZ + Math3D.cosD(carYaw) * 4f
            }
            else -> {
                // Action follow / heroic low / tactical high
                val dist = if (camPreset == 2) 11.5f else if (camPreset == 1) 5.5f else 8.0f
                val height = if (camPreset == 2) 7.5f else if (camPreset == 1) 1.9f else 4.2f
                camX = Math3D.damp(camX, playerX * 0.72f, 6f, 1f / 60f)
                camY = Math3D.damp(camY, height, 6f, 1f / 60f)
                camZ = Math3D.damp(camZ, playerZ + dist, 6f, 1f / 60f)
                lookX = playerX
                lookY = 1.5f
                lookZ = playerZ - 2.5f
            }
        }
        Matrix.setLookAtM(viewMatrix, 0, camX + shakeX, camY + shakeY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    }

    private fun renderScene() {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (shader.programId == 0) return

        updateCamera()
        shader.use()
        val env = lighting.apply(shader, lightingPreset, camX, camY, camZ)

        when (sceneMode) {
            SceneMode.MENU_SHOWCASE -> {
                world.drawCity(shader, vpMatrix, env, graphicsQuality, simTime, 0f, 0f)
                // Heroic Sheru Bhai standing right in front of his luxury car on the grand boulevard!
                vehicles.drawVehicle(shader, vpMatrix, showcaseVehicle, showcasePaint, -2.1f, 0f, -2.8f, yawDeg = 32f)
                characters.drawSheru(
                    shader, vpMatrix,
                    x = 0.2f, y = 0f, z = 0.8f,
                    yawDeg = -14f,
                    walkPhase = simTime * 1.6f,
                    speedRatio = 0.08f,
                    timeSec = simTime,
                    costume = showcaseCostume,
                    sunglassesOn = sunglassesOn,
                    scale = 1.18f,
                )
                if (env.showRain) world.drawRain(shader, vpMatrix, 0f, 0f, simTime, graphicsQuality.rainCount)
            }
            SceneMode.GARAGE_SHOWROOM -> {
                world.drawGarageShowroom(shader, vpMatrix)
                vehicles.drawVehicle(shader, vpMatrix, showcaseVehicle, showcasePaint, 0f, 0.24f, 0f, yawDeg = 0f)
                // Sheru standing proudly beside his flagship vehicle
                characters.drawSheru(
                    shader, vpMatrix,
                    x = -2.85f, y = 0f, z = 1.4f,
                    yawDeg = 34f,
                    walkPhase = 0f,
                    speedRatio = 0f,
                    timeSec = simTime,
                    costume = SheruCostume.DEFAULT,
                    sunglassesOn = sunglassesOn,
                    scale = 1.02f,
                )
            }
            SceneMode.AUCTION_HALL -> {
                val snap = auction.snapshot()
                val lot = snap?.lot ?: StoryData.auctionLots.last()
                world.drawAuctionHall(shader, vpMatrix, lot, simTime, snap?.gavelAnim ?: 0f)
                // Sheru Bhai & rival bosses gathered around the circular velvet stage
                characters.drawSheru(shader, vpMatrix, 0f, 0f, 4.6f, 180f, 0f, 0f, simTime, SheruCostume.ROYAL_AUCTION, sunglassesOn, scale = 1.06f)
                characters.drawVillain(shader, vpMatrix, VillainType.BLACK_PANTHER, -4.4f, 0f, 2.2f, 118f, 0f, simTime)
                characters.drawVillain(shader, vpMatrix, VillainType.BLACK_TIGER, 4.4f, 0f, 2.2f, -118f, 0f, simTime)
                characters.drawVillain(shader, vpMatrix, VillainType.CHHOTE_BOSS, -3.2f, 0f, -2.8f, 42f, 0f, simTime)
            }
            SceneMode.CITY_DRIVING -> {
                world.drawCity(shader, vpMatrix, env, graphicsQuality, simTime, carX, carZ)
                vehicles.drawVehicle(
                    shader, vpMatrix, showcaseVehicle, showcasePaint,
                    carX, 0f, carZ, carYaw, carPitch, carRoll,
                    carWheelSpin, carSteerDeg,
                    braking = input.brake || input.handbrake,
                    nitro = input.nitro && nitro > 2f && input.gas,
                )
                if (showcaseVehicle.shapeKind == 4) {
                    characters.drawSheru(
                        shader, vpMatrix,
                        x = carX, y = 0.28f, z = carZ - 0.12f,
                        yawDeg = carYaw,
                        walkPhase = 0f,
                        speedRatio = 0f,
                        timeSec = simTime,
                        costume = SheruCostume.DRIVING,
                        sunglassesOn = sunglassesOn,
                        scale = 0.90f,
                    )
                }
                checkpoints.firstOrNull()?.let { (cx, cz) ->
                    world.drawCheckpoint(shader, vpMatrix, cx, cz, simTime)
                }
                if (env.showRain) world.drawRain(shader, vpMatrix, carX, carZ, simTime, graphicsQuality.rainCount)
            }
            SceneMode.CITY_ACTION, SceneMode.CUTSCENE_ROYAL -> {
                world.drawCity(shader, vpMatrix, env, graphicsQuality, simTime, playerX, playerZ)
                characters.drawSheru(
                    shader, vpMatrix, playerX, 0f, playerZ, playerYaw,
                    walkPhase, speedRatio, simTime, showcaseCostume,
                    sunglassesOn, holdingBlaster = !victoryPose, victoryPose = victoryPose,
                )
                for (e in enemies) {
                    if (!e.alive) continue
                    if (e.isBoss && e.villain != null) {
                        characters.drawVillain(shader, vpMatrix, e.villain, e.x, 0f, e.z, e.yaw, e.walkPhase, simTime, e.hitFlash)
                    } else {
                        characters.drawGuard(shader, vpMatrix, e.x, 0f, e.z, e.yaw, e.walkPhase, simTime, e.hitFlash)
                    }
                }
                for ((cx, cz) in clues) {
                    world.drawClue(shader, vpMatrix, cx, cz, simTime)
                }
                if (!rescuedPrince) {
                    princePos?.let { (px, pz) ->
                        characters.drawPrince(shader, vpMatrix, px, 0f, pz, simTime)
                        world.drawCheckpoint(shader, vpMatrix, px, pz, simTime)
                    }
                }
                if (env.showRain) world.drawRain(shader, vpMatrix, playerX, playerZ, simTime, graphicsQuality.rainCount)
            }
        }

        // Particles
        for (p in particles) {
            world.drawParticle(shader, vpMatrix, p.x, p.y, p.z, p.size, p.r, p.g, p.b, (p.life / p.maxLife).coerceIn(0f, 1f))
        }
    }

    private fun pushHudSnapshot() {
        val boss = enemies.firstOrNull { it.isBoss && it.alive }
        val aliveCount = enemies.count { it.alive }
        val distGoal = when (sceneMode) {
            SceneMode.CITY_DRIVING -> checkpoints.firstOrNull()?.let { Math3D.distXZ(carX, carZ, it.first, it.second).toInt() } ?: 0
            SceneMode.CITY_ACTION -> {
                val target = clues.firstOrNull() ?: princePos?.takeIf { !rescuedPrince }
                target?.let { Math3D.distXZ(playerX, playerZ, it.first, it.second).toInt() } ?: 0
            }
            else -> 0
        }
        val objText = when (sceneMode) {
            SceneMode.CITY_DRIVING -> "Gate ${checkpointsTotal - checkpoints.size + 1}/$checkpointsTotal • ${distGoal}m"
            SceneMode.CITY_ACTION -> buildString {
                if (aliveCount > 0) append("Neutralize $aliveCount")
                if (clues.isNotEmpty()) {
                    if (isNotEmpty()) append(" • ")
                    append("Clues ${clues.size}")
                }
                if (princePos != null && !rescuedPrince) {
                    if (isNotEmpty()) append(" • ")
                    append("Rescue Prince")
                }
                if (isEmpty()) append("Objective Complete")
            }
            else -> activeMission?.summary ?: ""
        }
        val prompt = if (sceneMode == SceneMode.CITY_ACTION && !rescuedPrince) {
            princePos?.takeIf { Math3D.distXZ(playerX, playerZ, it.first, it.second) < 4.5f }
                ?.let { "RESCUE PRINCE" }
        } else null

        val camLabel = when (camPreset) {
            0 -> "Follow"
            1 -> "Heroic Low"
            else -> "Tactical High"
        }

        _hudState.value = HudSnapshot(
            sceneMode = sceneMode,
            mission = activeMission,
            playerHp = playerHp,
            playerMaxHp = playerMaxHp,
            ammo = ammo,
            maxAmmo = maxAmmo,
            reloading = reloading,
            enemiesRemaining = aliveCount,
            enemiesTotal = enemies.size,
            cluesCollected = (cluesTotal - clues.size).coerceAtLeast(0),
            cluesTotal = cluesTotal,
            checkpointsPassed = (checkpointsTotal - checkpoints.size).coerceAtLeast(0),
            checkpointsTotal = checkpointsTotal,
            rescuedPrince = rescuedPrince,
            bossName = boss?.villain?.displayName,
            bossHp = boss?.hp ?: 0f,
            bossMaxHp = boss?.maxHp ?: 100f,
            timeRemainingSec = missionTimer.coerceAtLeast(0f),
            speedKmh = (kotlin.math.abs(carSpeed) * 4.4f).toInt(),
            nitro = nitro,
            drifting = drifting,
            hornActive = hornTimer > 0f,
            distanceToGoal = distGoal,
            objectiveText = objText,
            interactPrompt = prompt,
            activeDialogue = activeDialogue,
            paused = paused,
            auction = auction.snapshot(),
            cameraPresetName = camLabel,
            fpsEstimate = fpsEstimate,
            comboCount = comboCount,
        )
    }

    fun dispose() {
        shader.dispose()
        glReady = false
    }
}
