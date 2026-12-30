package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Currency
import com.example.data.DonRank
import com.example.data.SaveData
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.GlassBlack
import com.example.ui.theme.GlassGoldBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftSilver
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Shared top cinematic HUD bar matching the exact layout of the attached game screenshots:
 * Sheru Bhai avatar + Don Level + HP bar | Cash (₹2,500 Cr) | Diamonds (250) | Bonus / Trophy / Settings / Pause
 */
@Composable
fun CinematicTopHudBar(
    saveData: SaveData,
    hp: Int,
    maxHp: Int,
    onProfile: () -> Unit,
    onBonus: () -> Unit,
    onLeaderboard: () -> Unit,
    onSettings: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rank = DonRank.forReputation(saveData.reputation)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Avatar + Name + Rank + Health Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1.15f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xD80A0C12))
                .border(1.2.dp, GlassGoldBorder, RoundedCornerShape(28.dp))
                .clickable(onClick = onProfile)
                .padding(end = 10.dp, top = 3.dp, bottom = 3.dp, start = 3.dp)
                .testTag("hud_profile_card"),
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                GuardedDrawableImage(
                    resId = R.drawable.sheru_ref_suv,
                    contentDescription = "Sheru Bhai avatar",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(2.dp, BrightGold, CircleShape),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBlack,
                    border = BorderStroke(1.dp, BrightGold),
                    modifier = Modifier.offset(y = 4.dp),
                ) {
                    Text(
                        text = "Lv.${saveData.donLevel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = BrightGold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Sheru Bhai",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = ChampagneWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("♛", color = BrightGold, fontSize = 11.sp)
                }
                Text(
                    text = rank.title,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = BrightGold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Box(contentAlignment = Alignment.Center) {
                    LinearProgressIndicator(
                        progress = { (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = CrimsonAlert,
                        trackColor = Color(0xFF331116),
                    )
                    Text(
                        text = "$hp / $maxHp",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                        color = ChampagneWhite,
                    )
                }
            }
        }

        // Cash + Diamonds compact stacked or side-by-side
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.End,
        ) {
            CurrencyChip(
                prefix = "₹",
                text = Currency.formatRupeeCr(saveData.walletCrore).removePrefix("₹"),
                accent = Color(0xFF3AE374),
                onClick = onBonus,
                tag = "hud_cash_chip",
            )
            CurrencyChip(
                prefix = "◆",
                text = "${saveData.diamonds}",
                accent = Color(0xFF4FC3F7),
                onClick = onBonus,
                tag = "hud_diamond_chip",
            )
        }

        // Right quick icon buttons
        Surface(
            shape = CircleShape,
            color = Color(0xD80A0C12),
            border = BorderStroke(1.dp, GlassGoldBorder),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBonus, modifier = Modifier.size(48.dp).testTag("hud_bonus_btn")) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = "Daily Bonus", tint = BrightGold, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onLeaderboard, modifier = Modifier.size(48.dp).testTag("hud_board_btn")) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = "Leaderboard", tint = BrightGold, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onSettings, modifier = Modifier.size(48.dp).testTag("hud_settings_btn")) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = ChampagneWhite, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onPause, modifier = Modifier.size(48.dp).testTag("hud_pause_btn")) {
                    Icon(Icons.Filled.Pause, contentDescription = "Menu", tint = BrightGold, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun CurrencyChip(
    prefix: String,
    text: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xDF0A0C12),
        border = BorderStroke(1.dp, GlassGoldBorder),
        onClick = onClick,
        modifier = Modifier.testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(prefix, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = ChampagneWhite, maxLines = 1)
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(RoyalGold),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(11.dp))
            }
        }
    }
}

@Composable
fun MiniMapRadar(
    joyX: Float,
    joyY: Float,
    modifier: Modifier = Modifier,
) {
    val inf = rememberInfiniteTransition(label = "radar")
    val sweepDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )
    val headingRad = if (hypot(joyX, joyY) > 0.1f) atan2(joyY, joyX) else -1.57f

    Canvas(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(Color(0xD910161E))
            .border(2.dp, BrightGold, CircleShape),
    ) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        // Map grid lines representing city streets
        drawLine(Color(0x448594A6), Offset(0f, c.y), Offset(size.width, c.y), strokeWidth = 5f)
        drawLine(Color(0x448594A6), Offset(c.x, 0f), Offset(c.x, size.height), strokeWidth = 5f)
        drawLine(Color(0x336C7B8C), Offset(0f, c.y * 0.5f), Offset(size.width, c.y * 0.5f), strokeWidth = 2f)
        drawLine(Color(0x336C7B8C), Offset(c.x * 1.45f, 0f), Offset(c.x * 1.45f, size.height), strokeWidth = 2f)
        // Gold sweeping radar ray
        val rad = sweepDeg * Math.PI.toFloat() / 180f
        drawLine(
            brush = Brush.linearGradient(listOf(BrightGold.copy(alpha = 0.7f), Color.Transparent), c, Offset(c.x + cos(rad) * r, c.y + sin(rad) * r)),
            start = c,
            end = Offset(c.x + cos(rad) * r, c.y + sin(rad) * r),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round,
        )
        // Red objective markers
        drawCircle(CrimsonAlert, radius = 3.5f, center = Offset(c.x + r * 0.45f, c.y - r * 0.35f))
        drawCircle(BrightGold, radius = 3.2f, center = Offset(c.x - r * 0.38f, c.y - r * 0.25f))
        // Player arrow
        val p = Path().apply {
            val tipX = c.x + cos(headingRad) * 9f
            val tipY = c.y + sin(headingRad) * 9f
            val leftX = c.x + cos(headingRad + 2.4f) * 7f
            val leftY = c.y + sin(headingRad + 2.4f) * 7f
            val rightX = c.x + cos(headingRad - 2.4f) * 7f
            val rightY = c.y + sin(headingRad - 2.4f) * 7f
            moveTo(tipX, tipY); lineTo(leftX, leftY); lineTo(rightX, rightY); close()
        }
        drawPath(p, color = Color(0xFF3FA9FF))
        drawPath(p, color = Color.White, style = Stroke(1f))
    }
}

@Composable
fun CinematicJoystick(
    modifier: Modifier = Modifier,
    onChange: (Float, Float) -> Unit,
) {
    val maxPx = with(LocalDensity.current) { 36.dp.toPx() }
    var offX by remember { mutableFloatStateOf(0f) }
    var offY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(104.dp)
            .clip(CircleShape)
            .background(Color(0x880B0D14))
            .border(1.8.dp, GlassGoldBorder, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    fun upd(px: Float, py: Float) {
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
                    upd(down.position.x, down.position.y)
                    do {
                        val ev = awaitPointerEvent()
                        val pt = ev.changes.firstOrNull { it.id == down.id }
                        if (pt != null && pt.pressed) {
                            upd(pt.position.x, pt.position.y)
                            pt.consume()
                        }
                    } while (ev.changes.any { it.id == down.id && it.pressed })
                    offX = 0f; offY = 0f
                    onChange(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("▲", color = ChampagneWhite.copy(alpha = 0.65f), fontSize = 9.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp))
        Text("▼", color = ChampagneWhite.copy(alpha = 0.65f), fontSize = 9.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp))
        Text("◀", color = ChampagneWhite.copy(alpha = 0.65f), fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterStart).padding(start = 7.dp))
        Text("▶", color = ChampagneWhite.copy(alpha = 0.65f), fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 7.dp))
        Box(
            modifier = Modifier
                .offset { IntOffset(offX.roundToInt(), offY.roundToInt()) }
                .size(42.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(BrightGold, RoyalGold)))
                .border(1.5.dp, ChampagneWhite.copy(alpha = 0.8f), CircleShape),
        )
    }
}
