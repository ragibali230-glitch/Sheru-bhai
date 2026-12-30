package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Currency
import com.example.data.SaveData
import com.example.data.StoryData
import com.example.ui.SheruViewModel
import com.example.ui.components.CinematicBackdrop
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.GlassGoldBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftSilver
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Interactive HD Drive & Ride Mode starring Sheru Bhai's black Thar-style SUV, SHERU 01 Sedan,
 * Royal Cruiser Superbike, Golden Supercar, and Armored Boss SUV with speed lines, parallax tilt,
 * nitro glow, engine roar audio, and mobile touch controls.
 */
@Composable
fun CinematicDriveScreen(
    saveData: SaveData,
    viewModel: SheruViewModel,
) {
    BackHandler { viewModel.goBack() }

    var selectedId by remember { mutableStateOf(saveData.selectedVehicleId) }
    val spec = StoryData.findVehicle(selectedId)

    var speed by remember { mutableFloatStateOf(0f) }
    var steer by remember { mutableFloatStateOf(0f) }
    var nitro by remember { mutableFloatStateOf(100f) }
    var distanceM by remember { mutableFloatStateOf(0f) }
    var checkpoints by remember { mutableIntStateOf(0) }
    var gasHeld by remember { mutableStateOf(false) }
    var brakeHeld by remember { mutableStateOf(false) }
    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }
    var nitroHeld by remember { mutableStateOf(false) }
    var flashAlpha by remember { mutableFloatStateOf(0f) }
    var shakeX by remember { mutableFloatStateOf(0f) }
    var streakPhase by remember { mutableFloatStateOf(0f) }

    val backdropRes = when (spec.shapeKind) {
        1 -> R.drawable.sheru_ref_suv
        0 -> R.drawable.sheru_scene_lobby
        else -> R.drawable.sheru_ref_palace
    }

    LaunchedEffect(gasHeld, brakeHeld, leftHeld, rightHeld, nitroHeld, selectedId) {
        var sndTick = 0
        while (true) {
            delay(30)
            val maxSpd = if (nitroHeld && nitro > 2f) spec.baseSpeed * 6.2f else spec.baseSpeed * 4.8f
            when {
                gasHeld -> speed = (speed + (if (nitroHeld) 10.5f else 6.0f)).coerceAtMost(maxSpd)
                brakeHeld -> speed = (speed - 11f).coerceAtLeast(0f)
                else -> speed = (speed - 2.6f).coerceAtLeast(0f)
            }
            val targetSteer = (if (leftHeld) -1f else 0f) + (if (rightHeld) 1f else 0f)
            steer += (targetSteer - steer) * 0.22f
            if (nitroHeld && gasHeld && nitro > 1f) {
                nitro = (nitro - 1.3f).coerceAtLeast(0f)
                shakeX = (Random.nextFloat() - 0.5f) * 8f
            } else {
                nitro = (nitro + 0.4f).coerceAtMost(100f)
                shakeX *= 0.8f
            }
            flashAlpha = (flashAlpha - 0.1f).coerceAtLeast(0f)
            streakPhase += (speed / 280f) * 0.18f
            distanceM += speed * 0.015f
            val newCp = (distanceM / 200f).toInt()
            if (newCp > checkpoints) {
                checkpoints = newCp
                viewModel.audioManager.playCheckpoint()
                viewModel.awardDriveCheckpoint(150L)
            }
            sndTick++
            if (speed > 18f && sndTick % 6 == 0) {
                viewModel.audioManager.playEnginePulse((speed / 260f).coerceIn(0f, 1.3f), nitroHeld && gasHeld)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CinematicBackdrop(
            resId = backdropRes,
            contentDescription = "Sheru Bhai luxury driving scene",
            parallaxX = steer * 1.45f,
            parallaxY = -(speed / 280f) * 0.5f,
            extraZoom = 1.04f + (speed / 280f) * 0.14f + (if (nitroHeld && gasHeld) 0.05f else 0f),
            shakeX = shakeX,
        )

        // Speed Lines & Nitro Burst Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spdNorm = (speed / 220f).coerceIn(0f, 1f)
            if (spdNorm > 0.1f) {
                val c = Offset(size.width / 2f, size.height * 0.42f)
                for (i in 0 until 18) {
                    val ang = (i * 20f + streakPhase * 45f) * Math.PI.toFloat() / 180f
                    val r0 = size.minDimension * 0.28f + ((i * 37f + streakPhase * 220f) % 140f)
                    val r1 = r0 + 60f + spdNorm * 110f
                    val col = if (nitroHeld && gasHeld) Color(0xAA4FC3F7) else Color(0x77FFE082)
                    drawLine(
                        color = col.copy(alpha = spdNorm * 0.55f),
                        start = Offset(c.x + cos(ang) * r0, c.y + sin(ang) * r0),
                        end = Offset(c.x + cos(ang) * r1, c.y + sin(ang) * r1),
                        strokeWidth = 3f,
                    )
                }
            }
            if (flashAlpha > 0.05f) {
                drawCircle(Color(0xFFFFD54F).copy(alpha = flashAlpha * 0.65f), radius = 140f, center = Offset(size.width * 0.5f, size.height * 0.5f))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = { viewModel.goBack() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC0A0C12))
                        .border(1.dp, GlassGoldBorder, CircleShape)
                        .testTag("drive_back_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BrightGold)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xDC0A0C12),
                    border = BorderStroke(1.dp, BrightGold),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${speed.toInt()} KM/H", style = MaterialTheme.typography.labelLarge, color = BrightGold)
                        Text("${distanceM.toInt()}m", style = MaterialTheme.typography.labelMedium, color = ChampagneWhite)
                        Text("CP $checkpoints", style = MaterialTheme.typography.labelMedium, color = Color(0xFF3AE374))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xDC0A0C12),
                    border = BorderStroke(1.dp, GlassGoldBorder),
                ) {
                    Text(Currency.formatRupeeCr(saveData.walletCrore), style = MaterialTheme.typography.labelSmall, color = BrightGold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                }
            }

            // Quick Vehicle Switcher Strip
            LazyRow(
                modifier = Modifier.padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(StoryData.vehicles) { v ->
                    val owned = saveData.ownedVehicles.contains(v.id)
                    val active = v.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) RoyalGold else Color(0xCC0A0C12),
                        border = BorderStroke(1.dp, if (active) BrightGold else GlassGoldBorder),
                        onClick = {
                            if (owned) {
                                selectedId = v.id
                                speed = 0f
                                viewModel.audioManager.playClick()
                            } else {
                                viewModel.buyOrSelectVehicle(v.id)
                                if (viewModel.saveData.value.ownedVehicles.contains(v.id)) selectedId = v.id
                            }
                        },
                        modifier = Modifier.testTag("drive_pick_${v.id}"),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(v.name, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = if (active) ObsidianBlack else ChampagneWhite)
                            Text(if (owned) "READY" else Currency.formatRupeeCr(v.priceCrore), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = if (active) ObsidianBlack else BrightGold)
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Nitro Bar
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("NITRO", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4FC3F7))
                Spacer(Modifier.width(8.dp))
                LinearProgressIndicator(
                    progress = { (nitro / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.width(120.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF4FC3F7),
                    trackColor = Color(0xFF152230),
                )
            }

            // Bottom Driving Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DriveHoldBtn("LEFT", Icons.AutoMirrored.Filled.KeyboardArrowLeft, 64, "drive_left_btn") { leftHeld = it }
                    DriveHoldBtn("RIGHT", Icons.AutoMirrored.Filled.KeyboardArrowRight, 64, "drive_right_btn") { rightHeld = it }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DriveTapBtn("HORN", Icons.Filled.Campaign, 50, "drive_horn_btn") {
                            viewModel.audioManager.playHorn()
                        }
                        DriveTapBtn("FIRE", Icons.Filled.LocalFireDepartment, 50, "drive_fire_btn", accent = AmberWarning) {
                            flashAlpha = 1f
                            viewModel.audioManager.playShot()
                        }
                        DriveHoldBtn("NITRO", Icons.Filled.Bolt, 54, "drive_nitro_btn", accent = Color(0xFF4FC3F7)) {
                            nitroHeld = it
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DriveHoldBtn("BRAKE", Icons.Filled.Pause, 60, "drive_brake_btn", accent = CrimsonAlert) { brakeHeld = it }
                        DriveHoldBtn("GAS", Icons.Filled.PlayArrow, 70, "drive_gas_btn", highlight = true) { gasHeld = it }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriveHoldBtn(
    label: String,
    icon: ImageVector,
    sizeDp: Int,
    tag: String,
    highlight: Boolean = false,
    accent: Color = BrightGold,
    onHold: (Boolean) -> Unit,
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (highlight) RoyalGold else Color(0xD80A0C12))
            .border(1.8.dp, if (highlight) BrightGold else accent.copy(alpha = 0.8f), CircleShape)
            .testTag(tag)
            .pointerInput(tag) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onHold(true)
                    waitForUpOrCancellation()
                    onHold(false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = if (highlight) ObsidianBlack else accent, modifier = Modifier.size((sizeDp * 0.38f).dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold), color = if (highlight) ObsidianBlack else ChampagneWhite)
        }
    }
}

@Composable
private fun DriveTapBtn(
    label: String,
    icon: ImageVector,
    sizeDp: Int,
    tag: String,
    accent: Color = BrightGold,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.size(sizeDp.dp).testTag(tag),
        shape = CircleShape,
        color = Color(0xD80A0C12),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.8f)),
        onClick = onClick,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = SoftSilver)
        }
    }
}
