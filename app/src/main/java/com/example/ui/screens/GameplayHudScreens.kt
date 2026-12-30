package com.example.ui.screens

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppScreen
import com.example.data.Currency
import com.example.data.HudSnapshot
import com.example.data.MissionResult
import com.example.data.SceneMode
import com.example.engine.InputManager
import com.example.ui.SheruViewModel
import com.example.ui.components.LuxuryCard
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.RoyalOutlineButton
import com.example.ui.components.StarRow
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.GlassBlack
import com.example.ui.theme.GlassGoldBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftSilver
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GameplayHudScreen(
    hud: HudSnapshot,
    viewModel: SheruViewModel,
) {
    BackHandler { viewModel.togglePause() }
    val input = viewModel.inputManager
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top HUD Strip
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GlassBlack,
                    border = BorderStroke(1.dp, GlassGoldBorder),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(
                            text = hud.mission?.title?.uppercase() ?: "ROYAL PATROL",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            color = BrightGold,
                            maxLines = 1,
                        )
                        Text(
                            text = hud.objectiveText,
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneWhite,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                // Mission timer
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GlassBlack,
                    border = BorderStroke(1.dp, if (hud.timeRemainingSec < 20f) CrimsonAlert else GlassGoldBorder),
                ) {
                    val mins = (hud.timeRemainingSec / 60f).toInt()
                    val secs = (hud.timeRemainingSec % 60f).toInt()
                    Text(
                        text = "%d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hud.timeRemainingSec < 20f) CrimsonAlert else BrightGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = { viewModel.cycleLighting() },
                    modifier = Modifier
                        .testTag("hud_lighting_btn")
                        .clip(CircleShape)
                        .background(GlassBlack),
                ) {
                    Icon(Icons.Filled.WbSunny, contentDescription = "Lighting Preset", tint = BrightGold, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { input.queueCameraCycle() },
                    modifier = Modifier
                        .testTag("hud_camera_btn")
                        .clip(CircleShape)
                        .background(GlassBlack),
                ) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch Camera", tint = ChampagneWhite, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { viewModel.togglePause() },
                    modifier = Modifier
                        .testTag("hud_pause_btn")
                        .clip(CircleShape)
                        .background(GlassBlack),
                ) {
                    Icon(Icons.Filled.Pause, contentDescription = stringResource(R.string.action_pause), tint = BrightGold, modifier = Modifier.size(22.dp))
                }
            }

            if (isPortrait) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.orientation_hint),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = SoftSilver.copy(alpha = 0.8f),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }

            // Boss Health Bar when active
            if (hud.bossName != null && hud.bossHp > 0f) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GlassBlack,
                    border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .align(Alignment.CenterHorizontally),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(
                            text = "BOSS: ${hud.bossName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CrimsonAlert,
                        )
                        Spacer(Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { (hud.bossHp / hud.bossMaxHp).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = CrimsonAlert,
                            trackColor = Color(0xFF2B1218),
                        )
                    }
                }
            }
        }

        // Hindi Sher-o-Shayari Dialogue Subtitle Banner
        hud.activeDialogue?.let { d ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xD80A0B10),
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 112.dp, start = 20.dp, end = 20.dp)
                    .widthIn(max = 520.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d.speaker.uppercase(), style = MaterialTheme.typography.labelSmall, color = BrightGold)
                    Text(d.hindiText, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = ChampagneWhite, textAlign = TextAlign.Center)
                    Text(d.englishSubtitle, style = MaterialTheme.typography.labelSmall, color = SoftSilver, textAlign = TextAlign.Center)
                }
            }
        }

        // Controls depending on mode
        if (hud.sceneMode == SceneMode.CITY_DRIVING) {
            DrivingControlsOverlay(hud = hud, input = input, onHorn = { viewModel.engine.triggerHorn() })
        } else {
            ActionControlsOverlay(hud = hud, input = input)
        }

        // Pause Modal
        if (hud.paused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB06070A)),
                contentAlignment = Alignment.Center,
            ) {
                LuxuryCard(
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 360.dp),
                    borderColor = BrightGold,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("PAUSED", style = MaterialTheme.typography.headlineLarge, color = BrightGold)
                        Spacer(Modifier.height(6.dp))
                        Text(hud.mission?.title ?: "", style = MaterialTheme.typography.bodyLarge, color = ChampagneWhite)
                        Spacer(Modifier.height(18.dp))
                        RoyalGoldButton(
                            text = stringResource(R.string.action_resume),
                            icon = Icons.Filled.PlayArrow,
                            onClick = { viewModel.togglePause() },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "pause_resume_btn",
                        )
                        Spacer(Modifier.height(10.dp))
                        hud.mission?.let { m ->
                            RoyalOutlineButton(
                                text = stringResource(R.string.action_retry),
                                icon = Icons.Filled.Replay,
                                onClick = { viewModel.startMission(m) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "pause_retry_btn",
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        RoyalOutlineButton(
                            text = "EXIT TO MENU",
                            onClick = { viewModel.goBack() },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "pause_exit_btn",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionControlsOverlay(
    hud: HudSnapshot,
    input: InputManager,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Player HP + Ammo compact readout above controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 148.dp, start = 16.dp, end = 16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GlassBlack,
                border = BorderStroke(1.dp, GlassGoldBorder),
            ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("HP", style = MaterialTheme.typography.labelSmall, color = EmeraldVictory)
                    Spacer(Modifier.width(6.dp))
                    LinearProgressIndicator(
                        progress = { (hud.playerHp / hud.playerMaxHp).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .width(82.dp)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (hud.playerHp < 35f) CrimsonAlert else EmeraldVictory,
                        trackColor = Color(0xFF1F2A24),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GlassBlack,
                border = BorderStroke(1.dp, GlassGoldBorder),
            ) {
                Text(
                    text = if (hud.reloading) "RELOADING..." else "AMMO ${hud.ammo}/${hud.maxAmmo}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hud.reloading) AmberWarning else BrightGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        // Virtual Joystick (Bottom Left)
        VirtualJoystick(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 18.dp)
                .testTag("action_joystick"),
            onChange = { x, y ->
                input.joyX = x
                input.joyY = y
            },
        )

        // Action Buttons (Bottom Right)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            hud.interactPrompt?.let { prompt ->
                RoyalGoldButton(
                    text = prompt,
                    onClick = { input.queueInteract() },
                    testTag = "action_interact_btn",
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                HoldActionPad("RUN", Icons.AutoMirrored.Filled.DirectionsRun, "action_run_btn") { pressed ->
                    input.running = pressed
                }
                TapActionPad("DODGE", Icons.Filled.Shield, "action_dodge_btn") {
                    input.queueDodge()
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                TapActionPad("RELOAD", Icons.Filled.Refresh, "action_reload_btn") {
                    input.queueReload()
                }
                HoldActionPad(
                    label = "FIRE",
                    icon = Icons.Filled.GpsFixed,
                    tag = "action_fire_btn",
                    highlight = true,
                    sizeDp = 74,
                ) { pressed ->
                    input.firing = pressed
                }
            }
        }
    }
}

@Composable
private fun DrivingControlsOverlay(
    hud: HudSnapshot,
    input: InputManager,
    onHorn: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Speedometer & Nitro readout
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GlassBlack,
            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 112.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${hud.speedKmh}", style = MaterialTheme.typography.headlineLarge, color = BrightGold)
                    Text("KM/H", style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                }
                Column(modifier = Modifier.width(86.dp)) {
                    Text(if (hud.drifting) "DRIFT!" else "NITRO", style = MaterialTheme.typography.labelSmall, color = if (hud.drifting) AmberWarning else Color(0xFF4FC3F7))
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { (hud.nitro / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF4FC3F7),
                        trackColor = Color(0xFF142430),
                    )
                }
            }
        }

        // Steering Left / Right (Bottom Left)
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HoldActionPad("LEFT", Icons.AutoMirrored.Filled.KeyboardArrowLeft, "drive_left_btn", sizeDp = 68) {
                input.steerLeft = it
            }
            HoldActionPad("RIGHT", Icons.AutoMirrored.Filled.KeyboardArrowRight, "drive_right_btn", sizeDp = 68) {
                input.steerRight = it
            }
        }

        // Nitro / Horn / Handbrake / Brake / Gas (Bottom Right)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TapActionPad("HORN", Icons.Filled.Campaign, "drive_horn_btn", sizeDp = 50) {
                    onHorn()
                }
                HoldActionPad("FIRE", Icons.Filled.GpsFixed, "drive_fire_btn", sizeDp = 50, accent = AmberWarning) {
                    input.firing = it
                }
                HoldActionPad("DRIFT", Icons.Filled.Shield, "drive_handbrake_btn", sizeDp = 50) {
                    input.handbrake = it
                }
                HoldActionPad("NITRO", Icons.Filled.Bolt, "drive_nitro_btn", sizeDp = 54, accent = Color(0xFF4FC3F7)) {
                    input.nitro = it
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HoldActionPad("BRAKE", Icons.Filled.Pause, "drive_brake_btn", sizeDp = 62, accent = CrimsonAlert) {
                    input.brake = it
                }
                HoldActionPad("GAS", Icons.Filled.PlayArrow, "drive_gas_btn", sizeDp = 72, highlight = true) {
                    input.gas = it
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    onChange: (Float, Float) -> Unit,
) {
    val maxPx = with(LocalDensity.current) { 42.dp.toPx() }
    var offX by remember { mutableFloatStateOf(0f) }
    var offY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(Color(0x660B0D14))
            .border(1.5.dp, GlassGoldBorder, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    fun update(px: Float, py: Float) {
                        var dx = px - cx
                        var dy = py - cy
                        val d = hypot(dx, dy)
                        if (d > maxPx) {
                            dx = dx / d * maxPx
                            dy = dy / d * maxPx
                        }
                        offX = dx; offY = dy
                        onChange(dx / maxPx, dy / maxPx)
                    }
                    update(down.position.x, down.position.y)
                    do {
                        val ev = awaitPointerEvent()
                        val pt = ev.changes.firstOrNull { it.id == down.id }
                        if (pt != null && pt.pressed) {
                            update(pt.position.x, pt.position.y)
                            pt.consume()
                        }
                    } while (ev.changes.any { it.id == down.id && it.pressed })
                    offX = 0f; offY = 0f
                    onChange(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(offX.roundToInt(), offY.roundToInt()) }
                .size(46.dp)
                .clip(CircleShape)
                .background(RoyalGold.copy(alpha = 0.85f))
                .border(2.dp, BrightGold, CircleShape),
        )
    }
}

@Composable
private fun HoldActionPad(
    label: String,
    icon: ImageVector,
    tag: String,
    sizeDp: Int = 58,
    highlight: Boolean = false,
    accent: Color = BrightGold,
    onPressChanged: (Boolean) -> Unit,
) {
    Box(
        modifier = Modifier
            .testTag(tag)
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (highlight) RoyalGold.copy(alpha = 0.88f) else GlassBlack)
            .border(1.5.dp, if (highlight) BrightGold else accent.copy(alpha = 0.72f), CircleShape)
            .pointerInput(tag) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChanged(true)
                    waitForUpOrCancellation()
                    onPressChanged(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlight) ObsidianBlack else accent,
                modifier = Modifier.size((sizeDp * 0.36f).dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = if (highlight) ObsidianBlack else ChampagneWhite,
            )
        }
    }
}

@Composable
private fun TapActionPad(
    label: String,
    icon: ImageVector,
    tag: String,
    sizeDp: Int = 54,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .testTag(tag)
            .size(sizeDp.dp),
        shape = CircleShape,
        color = GlassBlack,
        border = BorderStroke(1.2.dp, GlassGoldBorder),
        onClick = onClick,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = BrightGold, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = ChampagneWhite)
        }
    }
}

@Composable
fun MissionResultScreen(
    result: MissionResult,
    viewModel: SheruViewModel,
) {
    BackHandler { viewModel.navigate(AppScreen.CHAPTER_SELECT) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE006070A))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        LuxuryCard(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            borderColor = if (result.victory) BrightGold else CrimsonAlert,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = result.headline,
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (result.victory) BrightGold else CrimsonAlert,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = result.mission.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneWhite,
                )
                Spacer(Modifier.height(10.dp))
                StarRow(result.stars)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = result.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftSilver,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("+${Currency.format(result.earnedCrore)}", style = MaterialTheme.typography.titleLarge, color = BrightGold)
                        Text("REWARD", style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("+${result.earnedRep}", style = MaterialTheme.typography.titleLarge, color = EmeraldVictory)
                        Text("REPUTATION", style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${result.elapsedSec}s", style = MaterialTheme.typography.titleLarge, color = ChampagneWhite)
                        Text("TIME", style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                    }
                }
                Spacer(Modifier.height(18.dp))
                RoyalGoldButton(
                    text = if (result.victory) stringResource(R.string.action_continue) else stringResource(R.string.action_retry),
                    onClick = {
                        if (result.victory) {
                            viewModel.navigate(AppScreen.CHAPTER_SELECT)
                        } else {
                            viewModel.startMission(result.mission)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "result_primary_btn",
                )
                Spacer(Modifier.height(10.dp))
                RoyalOutlineButton(
                    text = "MAIN MENU",
                    onClick = { viewModel.navigate(AppScreen.MAIN_MENU) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "result_menu_btn",
                )
            }
        }
    }
}
