package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppScreen
import com.example.data.Currency
import com.example.data.DialogueLine
import com.example.data.MissionResult
import com.example.data.MissionSpec
import com.example.data.MissionType
import com.example.data.SaveData
import com.example.data.StoryData
import com.example.ui.SheruViewModel
import com.example.ui.components.CinematicBackdrop
import com.example.ui.components.CinematicJoystick
import com.example.ui.components.CinematicTopHudBar
import com.example.ui.components.LuxuryCard
import com.example.ui.components.MiniMapRadar
import com.example.ui.components.NonGameplayAdBanner
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.RoyalOutlineButton
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.GlassGoldBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftSilver
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class SparkFx(
    var x: Float, var y: Float,
    var vx: Float, var vy: Float,
    var life: Float, val color: Color, val size: Float,
)

private data class TracerFx(
    val x0: Float, val y0: Float,
    val x1: Float, val y1: Float,
    var life: Float,
)

private data class BlastFx(
    val x: Float, val y: Float, var life: Float,
)

private data class FloatingTextFx(
    val text: String, val x: Float, val y: Float, var life: Float, val color: Color,
)

private data class SceneEnemy(
    val id: Int,
    val name: String,
    val normX: Float, // normalized screen coordinates (0..1)
    val normY: Float,
    val hp: Int,
    val maxHp: Int,
)

@Composable
fun CinematicLobbyScreen(
    saveData: SaveData,
    viewModel: SheruViewModel,
) {
    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var aiming by remember { mutableStateOf(false) }
    var sprinting by remember { mutableStateOf(false) }
    var grenades by remember { mutableIntStateOf(5) }
    var shakeX by remember { mutableFloatStateOf(0f) }
    var shakeY by remember { mutableFloatStateOf(0f) }
    var muzzleFlash by remember { mutableFloatStateOf(0f) }
    var activeShayari by remember { mutableStateOf<DialogueLine?>(StoryData.shayariQuotes.first()) }
    val sparks = remember { mutableStateListOf<SparkFx>() }
    val tracers = remember { mutableStateListOf<TracerFx>() }
    val blasts = remember { mutableStateListOf<BlastFx>() }

    // Smooth VFX tick loop
    LaunchedEffect(Unit) {
        delay(4500)
        activeShayari = null
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(25)
            shakeX *= 0.78f
            shakeY *= 0.78f
            muzzleFlash = (muzzleFlash - 0.14f).coerceAtLeast(0f)
            val sIt = sparks.listIterator()
            while (sIt.hasNext()) {
                val p = sIt.next()
                p.life -= 0.055f
                if (p.life <= 0f) sIt.remove() else {
                    p.x += p.vx; p.y += p.vy; p.vy += 0.002f
                }
            }
            val tIt = tracers.listIterator()
            while (tIt.hasNext()) {
                val t = tIt.next(); t.life -= 0.14f
                if (t.life <= 0f) tIt.remove()
            }
            val bIt = blasts.listIterator()
            while (bIt.hasNext()) {
                val b = bIt.next(); b.life -= 0.045f
                if (b.life <= 0f) bIt.remove()
            }
        }
    }

    fun fireAction() {
        viewModel.unlockAudio()
        viewModel.audioManager.playShot()
        muzzleFlash = 1f
        shakeX = (Random.nextFloat() - 0.5f) * 18f
        shakeY = (Random.nextFloat() - 0.5f) * 12f
        val tx = 0.72f + (Random.nextFloat() - 0.5f) * 0.14f
        val ty = 0.44f + (Random.nextFloat() - 0.5f) * 0.08f
        tracers.add(TracerFx(0.54f, 0.42f, tx, ty, 1f))
        repeat(12) {
            val ang = Random.nextFloat() * 6.28f
            val spd = 0.008f + Random.nextFloat() * 0.018f
            sparks.add(SparkFx(tx, ty, cos(ang) * spd, sin(ang) * spd, 1f, if (it % 2 == 0) BrightGold else Color.White, 5f))
        }
    }

    fun grenadeAction() {
        viewModel.unlockAudio()
        if (grenades <= 0) {
            grenades = 5
        }
        grenades--
        viewModel.audioManager.playExplosion()
        shakeX = 28f
        shakeY = 20f
        val gx = 0.74f; val gy = 0.46f
        blasts.add(BlastFx(gx, gy, 1f))
        repeat(24) {
            val ang = Random.nextFloat() * 6.28f
            val spd = 0.010f + Random.nextFloat() * 0.025f
            sparks.add(SparkFx(gx, gy, cos(ang) * spd, sin(ang) * spd, 1f, if (it % 3 == 0) AmberWarning else BrightGold, 7f))
        }
        activeShayari = StoryData.shayariQuotes[Random.nextInt(StoryData.shayariQuotes.size)]
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Primary HD mansion + SHERU 01 car + helicopter lobby backdrop
        CinematicBackdrop(
            resId = R.drawable.sheru_scene_lobby,
            contentDescription = "Sheru Bhai standing before golden mansion with SHERU 01 black car and helicopter",
            parallaxX = joyX * (if (sprinting) 1.55f else 1f),
            parallaxY = joyY * (if (sprinting) 1.35f else 1f),
            extraZoom = if (aiming) 1.14f else if (sprinting) 1.06f else 1f,
            shakeX = shakeX,
            shakeY = shakeY,
        )

        // FX Canvas (Tracers, Muzzle Flash, Smoke & Golden Sparks, Aim Crosshair)
        CombatVfxOverlay(
            tracers = tracers,
            sparks = sparks,
            blasts = blasts,
            muzzleFlash = muzzleFlash,
            muzzleNorm = Offset(0.54f, 0.42f),
            showAimReticle = aiming,
            reticleNorm = Offset(0.5f + joyX * 0.14f, 0.45f + joyY * 0.10f),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            CinematicTopHudBar(
                saveData = saveData,
                hp = 100,
                maxHp = 100,
                onProfile = { viewModel.navigate(AppScreen.PROFILE) },
                onBonus = { viewModel.navigate(AppScreen.DAILY_BONUS) },
                onLeaderboard = { viewModel.navigate(AppScreen.LEADERBOARD) },
                onSettings = { viewModel.navigate(AppScreen.SETTINGS) },
                onPause = { viewModel.navigate(AppScreen.CHAPTER_SELECT) },
            )

            // Main interactive play zone
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Left side: Mini-map + Objective Card + Joystick
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MiniMapRadar(joyX = joyX, joyY = joyY)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xDC0A0C12),
                        border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.8f)),
                        onClick = { viewModel.startFreeAuction() },
                        modifier = Modifier.testTag("lobby_objective_card"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("!", color = ObsidianBlack, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(BrightGold)
                                    .padding(top = 1.dp),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.width(7.dp))
                            Column {
                                Text("Main Mission:", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = BrightGold)
                                Text("Reach the Auction Hall", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = ChampagneWhite)
                            }
                        }
                    }
                }

                // Dynamic Hindi Sher-o-Shayari banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeShayari != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp, start = 96.dp, end = 96.dp),
                ) {
                    activeShayari?.let { q ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xD80A0C12),
                            border = BorderStroke(0.9.dp, GlassGoldBorder),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(q.hindiText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BrightGold, textAlign = TextAlign.Center, maxLines = 2)
                                Text(q.englishSubtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = ChampagneWhite, textAlign = TextAlign.Center, maxLines = 1)
                            }
                        }
                    }
                }

                // Bottom Left Joystick + Drive Button
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CinematicJoystick(
                        modifier = Modifier.testTag("lobby_joystick"),
                        onChange = { x, y -> joyX = x; joyY = y },
                    )
                    ActionCircleButton(
                        label = "DRIVE",
                        icon = Icons.Filled.DirectionsCar,
                        sizeDp = 56,
                        tag = "lobby_drive_btn",
                        onClick = { viewModel.openDriveMode() },
                    )
                }

                // Bottom Right Action Cluster: Aim, Run, Grenade, Fire
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionCircleButton(
                            label = if (aiming) "AIM ON" else "AIM",
                            icon = Icons.Filled.GpsFixed,
                            sizeDp = 52,
                            highlighted = aiming,
                            tag = "lobby_aim_btn",
                            onClick = { aiming = !aiming; viewModel.audioManager.playClick() },
                        )
                        ActionCircleButton(
                            label = if (sprinting) "FAST" else "RUN",
                            icon = Icons.AutoMirrored.Filled.DirectionsRun,
                            sizeDp = 52,
                            highlighted = sprinting,
                            tag = "lobby_run_btn",
                            onClick = { sprinting = !sprinting; viewModel.audioManager.playClick() },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            ActionCircleButton(
                                label = "BLAST",
                                icon = Icons.Filled.Whatshot,
                                sizeDp = 56,
                                accent = AmberWarning,
                                tag = "lobby_grenade_btn",
                                onClick = { grenadeAction() },
                            )
                            Surface(
                                shape = CircleShape,
                                color = ObsidianBlack,
                                border = BorderStroke(1.dp, BrightGold),
                            ) {
                                Text("$grenades", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = BrightGold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                            }
                        }
                        ActionCircleButton(
                            label = "FIRE",
                            icon = Icons.Filled.LocalFireDepartment,
                            sizeDp = 70,
                            highlighted = true,
                            tag = "lobby_fire_btn",
                            onClick = { fireAction() },
                        )
                    }
                }
            }

            // Sleek Bottom Quick Mode Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xE007080C))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ModePillButton("RESCUE", Icons.Filled.PlayArrow, Modifier.weight(1f), highlight = true, tag = "lobby_mode_rescue") {
                    viewModel.startMission(StoryData.chapters.first().missions.first())
                }
                ModePillButton("AUCTION", Icons.Filled.Gavel, Modifier.weight(1f), tag = "lobby_mode_auction") {
                    viewModel.startFreeAuction()
                }
                ModePillButton("GARAGE", Icons.Filled.DirectionsCar, Modifier.weight(1f), tag = "lobby_mode_garage") {
                    viewModel.navigate(AppScreen.GARAGE)
                }
                ModePillButton("STORY", Icons.Filled.PlayArrow, Modifier.weight(1f), tag = "lobby_mode_story") {
                    viewModel.navigate(AppScreen.CHAPTER_SELECT)
                }
            }
            NonGameplayAdBanner()
        }
    }
}

@Composable
fun CinematicActionScreen(
    mission: MissionSpec,
    saveData: SaveData,
    viewModel: SheruViewModel,
) {
    BackHandler { viewModel.goBack() }

    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var aiming by remember { mutableStateOf(false) }
    var sprinting by remember { mutableStateOf(false) }
    var playerHp by remember { mutableIntStateOf(100) }
    var grenades by remember { mutableIntStateOf(5) }
    var wave by remember { mutableIntStateOf(1) }
    val totalWaves = if (mission.type == MissionType.BOSS_BATTLE) 3 else 2
    var timeLeft by remember { mutableIntStateOf(mission.timeLimitSec.coerceIn(60, 180)) }
    var selectedTargetIdx by remember { mutableIntStateOf(0) }
    var missionOver by remember { mutableStateOf<MissionResult?>(null) }

    var shakeX by remember { mutableFloatStateOf(0f) }
    var shakeY by remember { mutableFloatStateOf(0f) }
    var muzzleFlash by remember { mutableFloatStateOf(0f) }
    var hitEdgeAlpha by remember { mutableFloatStateOf(0f) }
    var activeLine by remember { mutableStateOf<DialogueLine?>(mission.introDialogue) }

    val enemies = remember {
        mutableStateListOf(
            SceneEnemy(1, "Black Panther", 0.62f, 0.45f, 100, 100),
            SceneEnemy(2, "Syndicate Guard", 0.76f, 0.47f, 80, 80),
            SceneEnemy(3, "Black Tiger", 0.90f, 0.45f, 110, 110),
        )
    }
    val sparks = remember { mutableStateListOf<SparkFx>() }
    val tracers = remember { mutableStateListOf<TracerFx>() }
    val blasts = remember { mutableStateListOf<BlastFx>() }
    val popups = remember { mutableStateListOf<FloatingTextFx>() }

    fun spawnWave(nextWave: Int) {
        wave = nextWave
        grenades = (grenades + 2).coerceAtMost(8)
        val mult = 1f + (nextWave - 1) * 0.3f
        enemies.clear()
        enemies.add(SceneEnemy(1, "Black Panther", 0.62f, 0.45f, (100 * mult).toInt(), (100 * mult).toInt()))
        enemies.add(SceneEnemy(2, if (nextWave == totalWaves) "Chhote Boss" else "Syndicate Guard", 0.76f, 0.47f, (85 * mult).toInt(), (85 * mult).toInt()))
        enemies.add(SceneEnemy(3, "Black Tiger", 0.90f, 0.45f, (115 * mult).toInt(), (115 * mult).toInt()))
        activeLine = DialogueLine("Sheru Bhai", "अगली लहर सामने है — सफेद शेर रुकता नहीं!", "Next wave ahead—the white lion never stops!")
    }

    fun checkVictory() {
        if (enemies.all { it.hp <= 0 } && missionOver == null) {
            if (wave < totalWaves) {
                viewModel.audioManager.playCheckpoint()
                spawnWave(wave + 1)
            } else {
                viewModel.audioManager.playVictoryFanfare()
                val res = MissionResult(
                    mission = mission,
                    victory = true,
                    stars = if (playerHp >= 65) 3 else if (playerHp >= 35) 2 else 1,
                    earnedCrore = mission.rewardCrore,
                    earnedRep = mission.rewardRep,
                    elapsedSec = (mission.timeLimitSec - timeLeft).coerceAtLeast(12),
                    headline = "MISSION ACCOMPLISHED!",
                    subtitle = "Cleared all $totalWaves waves — earned +${Currency.formatRupeeCr(mission.rewardCrore)} & +35 Diamonds!",
                )
                missionOver = res
                viewModel.recordActionMissionResult(res, bonusDiamonds = 35)
            }
        }
    }

    fun fireShot() {
        if (missionOver != null) return
        viewModel.unlockAudio()
        viewModel.audioManager.playShot()
        muzzleFlash = 1f
        shakeX = (Random.nextFloat() - 0.5f) * 20f
        shakeY = (Random.nextFloat() - 0.5f) * 14f

        val aliveIndices = enemies.indices.filter { enemies[it].hp > 0 }
        if (aliveIndices.isEmpty()) return
        val idx = if (selectedTargetIdx in aliveIndices) selectedTargetIdx else aliveIndices.first()
        selectedTargetIdx = idx
        val target = enemies[idx]
        val dmg = if (aiming) 42 else 28
        enemies[idx] = target.copy(hp = (target.hp - dmg).coerceAtLeast(0))

        tracers.add(TracerFx(0.50f, 0.39f, target.normX, target.normY + 0.04f, 1f))
        popups.add(FloatingTextFx("-$dmg", target.normX, target.normY - 0.04f, 1f, if (aiming) BrightGold else ChampagneWhite))
        repeat(14) {
            val ang = Random.nextFloat() * 6.28f
            val spd = 0.008f + Random.nextFloat() * 0.018f
            sparks.add(SparkFx(target.normX, target.normY + 0.04f, cos(ang) * spd, sin(ang) * spd, 1f, if (it % 2 == 0) BrightGold else AmberWarning, 6f))
        }
        if (enemies[idx].hp == 0) {
            viewModel.audioManager.playPickup()
            blasts.add(BlastFx(target.normX, target.normY + 0.04f, 0.85f))
        }
        checkVictory()
    }

    fun throwGrenade() {
        if (missionOver != null) return
        if (grenades <= 0) {
            viewModel.audioManager.playClick()
            return
        }
        viewModel.unlockAudio()
        grenades--
        viewModel.audioManager.playExplosion()
        shakeX = 32f; shakeY = 22f
        val blastDmg = 55
        enemies.indices.forEach { i ->
            val e = enemies[i]
            if (e.hp > 0) {
                enemies[i] = e.copy(hp = (e.hp - blastDmg).coerceAtLeast(0))
                blasts.add(BlastFx(e.normX, e.normY + 0.04f, 1f))
                popups.add(FloatingTextFx("BOOM -$blastDmg", e.normX, e.normY - 0.05f, 1f, AmberWarning))
            }
        }
        repeat(28) {
            val ang = Random.nextFloat() * 6.28f
            val spd = 0.012f + Random.nextFloat() * 0.026f
            sparks.add(SparkFx(0.75f, 0.48f, cos(ang) * spd, sin(ang) * spd, 1f, if (it % 2 == 0) AmberWarning else BrightGold, 7.5f))
        }
        activeLine = DialogueLine("Sheru Bhai", "धमाका देख लो, शेर कभी अकेला नहीं आता!", "Feel the blast—a lion always strikes loud!")
        checkVictory()
    }

    // Countdown timer + periodic enemy fireback
    LaunchedEffect(missionOver) {
        if (missionOver != null) return@LaunchedEffect
        var tick = 0
        while (missionOver == null && timeLeft > 0) {
            delay(1000)
            timeLeft--
            tick++
            if (tick == 4) activeLine = null
            if (tick % 3 == 0 && enemies.any { it.hp > 0 }) {
                val hit = if (sprinting) 3 else 7
                playerHp = (playerHp - hit).coerceAtLeast(0)
                hitEdgeAlpha = 0.55f
                viewModel.audioManager.playImpact()
                if (playerHp <= 0) {
                    missionOver = MissionResult(
                        mission = mission,
                        victory = false,
                        stars = 0,
                        earnedCrore = 0L,
                        earnedRep = 25,
                        elapsedSec = mission.timeLimitSec - timeLeft,
                        headline = "SHERU REGROUPING",
                        subtitle = "Enemy barrage broke through. Tap Retry to reclaim the mission!",
                    )
                }
            }
        }
        if (timeLeft <= 0 && missionOver == null) {
            missionOver = MissionResult(
                mission = mission,
                victory = false,
                stars = 0,
                earnedCrore = 0L,
                earnedRep = 25,
                elapsedSec = mission.timeLimitSec,
                headline = "TIME EXPIRED",
                subtitle = "Rivals retreated! Retry to rescue your son.",
            )
        }
    }

    // Smooth VFX simulation loop
    LaunchedEffect(Unit) {
        while (true) {
            delay(25)
            shakeX *= 0.78f; shakeY *= 0.78f
            muzzleFlash = (muzzleFlash - 0.14f).coerceAtLeast(0f)
            hitEdgeAlpha = (hitEdgeAlpha - 0.04f).coerceAtLeast(0f)
            val sIt = sparks.listIterator()
            while (sIt.hasNext()) {
                val p = sIt.next(); p.life -= 0.055f
                if (p.life <= 0f) sIt.remove() else { p.x += p.vx; p.y += p.vy; p.vy += 0.002f }
            }
            val tIt = tracers.listIterator()
            while (tIt.hasNext()) {
                val t = tIt.next(); t.life -= 0.15f
                if (t.life <= 0f) tIt.remove()
            }
            val bIt = blasts.listIterator()
            while (bIt.hasNext()) {
                val b = bIt.next(); b.life -= 0.04f
                if (b.life <= 0f) bIt.remove()
            }
            val pIt = popups.listIterator()
            while (pIt.hasNext()) {
                val pf = pIt.next(); pf.life -= 0.04f
                if (pf.life <= 0f) pIt.remove()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Primary HD daytime Action scene (Sheru firing vs Black Panther & Tiger!)
        CinematicBackdrop(
            resId = R.drawable.sheru_scene_action,
            contentDescription = "Sheru Bhai firing against Black Panther and Tiger enemies in bright daytime",
            parallaxX = joyX * (if (sprinting) 1.5f else 1f),
            parallaxY = joyY * 0.9f,
            extraZoom = if (aiming) 1.15f else 1.0f,
            shakeX = shakeX,
            shakeY = shakeY,
        )

        // Subtle crimson impact vignette when hit (no blood/gore!)
        if (hitEdgeAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(14.dp, CrimsonAlert.copy(alpha = hitEdgeAlpha)),
            )
        }

        // Live VFX overlay (bullet tracers, muzzle flash, sparks, billowing smoke, reticle)
        CombatVfxOverlay(
            tracers = tracers,
            sparks = sparks,
            blasts = blasts,
            muzzleFlash = muzzleFlash,
            muzzleNorm = Offset(0.50f, 0.39f),
            showAimReticle = aiming,
            reticleNorm = Offset(
                enemies.getOrNull(selectedTargetIdx)?.normX ?: 0.72f,
                enemies.getOrNull(selectedTargetIdx)?.normY ?: 0.45f,
            ),
        )

        // Live Enemy Health Bars positioned right over Black Panther, Guard & Tiger!
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wPx = constraints.maxWidth.toFloat()
            val hPx = constraints.maxHeight.toFloat()
            enemies.forEachIndexed { i, e ->
                if (e.hp > 0) {
                    val isTargeted = i == selectedTargetIdx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset { IntOffset((e.normX * wPx - 58f).roundToInt(), (e.normY * hPx - 95f).roundToInt()) }
                            .clickable { selectedTargetIdx = i; fireShot() }
                            .testTag("enemy_target_${e.id}"),
                    ) {
                        Text(
                            text = if (isTargeted) "▼ ${e.name}" else e.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = if (isTargeted) BrightGold else ChampagneWhite,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xCC0A0C12))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        LinearProgressIndicator(
                            progress = { (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .width(64.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .border(0.8.dp, if (isTargeted) BrightGold else Color.Transparent, RoundedCornerShape(4.dp)),
                            color = CrimsonAlert,
                            trackColor = Color(0xFF280F14),
                        )
                    }
                }
            }
            popups.forEach { pf ->
                Text(
                    text = pf.text,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = pf.color.copy(alpha = pf.life.coerceIn(0f, 1f)),
                    modifier = Modifier.offset {
                        IntOffset((pf.x * wPx - 28f).roundToInt(), ((pf.y - (1f - pf.life) * 0.08f) * hPx).roundToInt())
                    },
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            CinematicTopHudBar(
                saveData = saveData,
                hp = playerHp,
                maxHp = 100,
                onProfile = { viewModel.navigate(AppScreen.PROFILE) },
                onBonus = { viewModel.navigate(AppScreen.DAILY_BONUS) },
                onLeaderboard = { viewModel.navigate(AppScreen.LEADERBOARD) },
                onSettings = { viewModel.navigate(AppScreen.SETTINGS) },
                onPause = { viewModel.goBack() },
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Mission Timer & Wave Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xDF0A0C12),
                    border = BorderStroke(1.2.dp, BrightGold),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 4.dp),
                ) {
                    val m = timeLeft / 60
                    val s = timeLeft % 60
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                        Text("Mission: ${if (mission.hasRescueObjective) "Rescue Your Son" else mission.title}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BrightGold)
                        Text("⏱ %02d:%02d  •  Wave $wave/$totalWaves".format(m, s), style = MaterialTheme.typography.labelMedium, color = if (timeLeft < 20) CrimsonAlert else ChampagneWhite)
                    }
                }

                // Dynamic Hindi Sher-o-Shayari banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeLine != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 56.dp, start = 20.dp, end = 20.dp),
                ) {
                    activeLine?.let { d ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xD80A0C12),
                            border = BorderStroke(0.9.dp, GlassGoldBorder),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(d.hindiText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BrightGold, textAlign = TextAlign.Center)
                                Text(d.englishSubtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = ChampagneWhite, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }

                // Left Joystick
                CinematicJoystick(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 14.dp)
                        .testTag("action_joystick"),
                    onChange = { x, y ->
                        joyX = x; joyY = y
                        if (x < -0.45f) selectedTargetIdx = 0
                        else if (x > 0.45f) selectedTargetIdx = 2
                        else if (kotlin.math.abs(y) > 0.45f) selectedTargetIdx = 1
                    },
                )

                // Right Controls: Aim, Run, Grenade (ammo), Fire
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionCircleButton(
                            label = if (aiming) "AIM ON" else "AIM",
                            icon = Icons.Filled.GpsFixed,
                            sizeDp = 54,
                            highlighted = aiming,
                            tag = "action_aim_btn",
                            onClick = { aiming = !aiming; viewModel.audioManager.playClick() },
                        )
                        ActionCircleButton(
                            label = if (sprinting) "DODGE" else "RUN",
                            icon = Icons.AutoMirrored.Filled.DirectionsRun,
                            sizeDp = 54,
                            highlighted = sprinting,
                            tag = "action_run_btn",
                            onClick = { sprinting = !sprinting; viewModel.audioManager.playClick() },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            ActionCircleButton(
                                label = "BLAST",
                                icon = Icons.Filled.Whatshot,
                                sizeDp = 58,
                                accent = AmberWarning,
                                tag = "action_grenade_btn",
                                onClick = { throwGrenade() },
                            )
                            Surface(
                                shape = CircleShape,
                                color = ObsidianBlack,
                                border = BorderStroke(1.dp, BrightGold),
                            ) {
                                Text("$grenades", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = BrightGold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                            }
                        }
                        ActionCircleButton(
                            label = "FIRE",
                            icon = Icons.Filled.LocalFireDepartment,
                            sizeDp = 74,
                            highlighted = true,
                            tag = "action_fire_btn",
                            onClick = { fireShot() },
                        )
                    }
                }
            }
        }

        // Victory / Failure Modal
        missionOver?.let { res ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD006070A)),
                contentAlignment = Alignment.Center,
            ) {
                LuxuryCard(
                    modifier = Modifier.padding(24.dp).widthIn(max = 390.dp).fillMaxWidth(),
                    borderColor = if (res.victory) BrightGold else CrimsonAlert,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(res.headline, style = MaterialTheme.typography.headlineLarge, color = if (res.victory) BrightGold else CrimsonAlert, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text(res.subtitle, style = MaterialTheme.typography.bodyMedium, color = ChampagneWhite, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(16.dp))
                        RoyalGoldButton(
                            text = if (res.victory) "BACK TO EMPIRE" else "RETRY MISSION",
                            icon = if (res.victory) Icons.Filled.PlayArrow else Icons.Filled.Replay,
                            onClick = {
                                if (res.victory) viewModel.navigate(AppScreen.MAIN_MENU)
                                else {
                                    missionOver = null
                                    playerHp = 100
                                    grenades = 5
                                    timeLeft = mission.timeLimitSec.coerceIn(60, 180)
                                    spawnWave(1)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "action_result_btn",
                        )
                        Spacer(Modifier.height(8.dp))
                        RoyalOutlineButton(
                            text = "AUCTION HALL",
                            icon = Icons.Filled.Gavel,
                            onClick = { viewModel.startFreeAuction() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CombatVfxOverlay(
    tracers: List<TracerFx>,
    sparks: List<SparkFx>,
    blasts: List<BlastFx>,
    muzzleFlash: Float,
    muzzleNorm: Offset,
    showAimReticle: Boolean,
    reticleNorm: Offset,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Bullet tracers
        for (t in tracers) {
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = t.life), BrightGold.copy(alpha = t.life)),
                    start = Offset(t.x0 * size.width, t.y0 * size.height),
                    end = Offset(t.x1 * size.width, t.y1 * size.height),
                ),
                start = Offset(t.x0 * size.width, t.y0 * size.height),
                end = Offset(t.x1 * size.width, t.y1 * size.height),
                strokeWidth = 6f * t.life + 1f,
                cap = StrokeCap.Round,
            )
        }
        // Bright muzzle flash starburst
        if (muzzleFlash > 0.05f) {
            val mp = Offset(muzzleNorm.x * size.width, muzzleNorm.y * size.height)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, AmberWarning, Color.Transparent), mp, 90f * muzzleFlash),
                radius = 90f * muzzleFlash,
                center = mp,
            )
        }
        // Grenade smoke & spark explosions (family-friendly — zero blood/gore!)
        for (b in blasts) {
            val bp = Offset(b.x * size.width, b.y * size.height)
            val rad = (1f - b.life) * 185f + 35f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFFFFD54F).copy(alpha = b.life * 0.9f),
                        Color(0xFFFF7043).copy(alpha = b.life * 0.65f),
                        Color(0xFF424242).copy(alpha = b.life * 0.48f),
                        Color.Transparent,
                    ),
                    bp,
                    rad,
                ),
                radius = rad,
                center = bp,
            )
            drawCircle(
                color = BrightGold.copy(alpha = b.life * 0.7f),
                radius = rad * 0.95f,
                center = bp,
                style = Stroke(width = 4f * b.life),
            )
        }
        // Flying sparks
        for (p in sparks) {
            drawCircle(
                color = p.color.copy(alpha = p.life.coerceIn(0f, 1f)),
                radius = p.size * p.life + 1f,
                center = Offset(p.x * size.width, p.y * size.height),
            )
        }
        // Tactical aiming reticle
        if (showAimReticle) {
            val rp = Offset(reticleNorm.x * size.width, reticleNorm.y * size.height)
            drawCircle(BrightGold, radius = 34f, center = rp, style = Stroke(2.5f))
            drawLine(BrightGold, Offset(rp.x - 46f, rp.y), Offset(rp.x - 20f, rp.y), strokeWidth = 2.5f)
            drawLine(BrightGold, Offset(rp.x + 20f, rp.y), Offset(rp.x + 46f, rp.y), strokeWidth = 2.5f)
            drawLine(BrightGold, Offset(rp.x, rp.y - 46f), Offset(rp.x, rp.y - 20f), strokeWidth = 2.5f)
            drawLine(BrightGold, Offset(rp.x, rp.y + 20f), Offset(rp.x, rp.y + 46f), strokeWidth = 2.5f)
        }
    }
}

@Composable
private fun ActionCircleButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    sizeDp: Int,
    tag: String,
    highlighted: Boolean = false,
    accent: Color = BrightGold,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(sizeDp.dp)
            .testTag(tag),
        shape = CircleShape,
        color = if (highlighted) RoyalGold else Color(0xD80A0C12),
        border = BorderStroke(2.dp, if (highlighted) BrightGold else accent.copy(alpha = 0.8f)),
        onClick = onClick,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) ObsidianBlack else accent,
                modifier = Modifier.size((sizeDp * 0.38f).dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = if (highlighted) ObsidianBlack else ChampagneWhite,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.height(48.dp).testTag(tag),
        shape = RoundedCornerShape(10.dp),
        color = if (highlight) RoyalGold else Color(0xD8141720),
        border = BorderStroke(1.dp, if (highlight) BrightGold else GlassGoldBorder),
        onClick = onClick,
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = if (highlight) ObsidianBlack else BrightGold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = if (highlight) ObsidianBlack else ChampagneWhite, maxLines = 1)
        }
    }
}
