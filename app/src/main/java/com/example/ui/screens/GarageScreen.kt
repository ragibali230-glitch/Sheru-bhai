package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CarPaint
import com.example.data.CarUpgradeState
import com.example.data.Currency
import com.example.data.LicensePlate
import com.example.data.SaveData
import com.example.data.StoryData
import com.example.data.UpgradeStat
import com.example.ui.SheruViewModel
import com.example.ui.components.LuxuryCard
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.GlassBlack
import com.example.ui.theme.GlassGoldBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftSilver

@Composable
fun GarageScreen(
    saveData: SaveData,
    selectedVehicleId: String,
    viewModel: SheruViewModel,
) {
    BackHandler { viewModel.goBack() }
    val spec = StoryData.findVehicle(selectedVehicleId)
    val owned = saveData.ownedVehicles.contains(spec.id)
    val equipped = saveData.selectedVehicleId == spec.id
    val carState = saveData.carStates[spec.id] ?: CarUpgradeState(paint = spec.defaultPaint)

    val showcaseRes = when (spec.shapeKind) {
        1 -> com.example.R.drawable.sheru_ref_suv
        0 -> com.example.R.drawable.sheru_scene_lobby
        else -> com.example.R.drawable.sheru_ref_palace
    }

    Box(modifier = Modifier.fillMaxSize()) {
        com.example.ui.components.CinematicBackdrop(
            resId = showcaseRes,
            contentDescription = "${spec.name} luxury showroom",
            showSunFlare = true,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x9906070A),
                        0.30f to Color.Transparent,
                        0.45f to Color(0x2206070A),
                        1f to Color(0xF206070A),
                    ),
                )
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            RoyalTopBar(
                title = "ROYAL GARAGE",
                subtitle = "Drag turntable to inspect 3D vehicle",
                walletCrore = saveData.walletCrore,
                onBack = { viewModel.goBack() },
            )

            // Leave upper viewport clear for the spinning 3D luxury vehicle + Sheru Bhai!
            Spacer(Modifier.weight(0.55f))

            // Customization & Upgrade Panel
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.85f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = Color(0xEA0B0D14),
                border = BorderStroke(1.dp, GlassGoldBorder),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        // Vehicle selector chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StoryData.vehicles) { v ->
                                val isSel = v.id == spec.id
                                val isOwn = saveData.ownedVehicles.contains(v.id)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSel) Color(0xFF2B220B) else GlassBlack,
                                    border = BorderStroke(1.dp, if (isSel) BrightGold else GlassGoldBorder.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .testTag("garage_car_${v.id}")
                                        .clickable { viewModel.previewVehicle(v.id) },
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(v.name, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = if (isSel) BrightGold else ChampagneWhite)
                                        Text(
                                            text = if (isOwn) "OWNED" else Currency.format(v.priceCrore),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOwn) EmeraldVictory else SoftSilver,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.name, style = MaterialTheme.typography.titleLarge, color = BrightGold)
                                Text(spec.subtitle, style = MaterialTheme.typography.bodyMedium, color = SoftSilver)
                            }
                            RoyalGoldButton(
                                text = when {
                                    equipped -> "EQUIPPED"
                                    owned -> "EQUIP"
                                    else -> "BUY ${Currency.format(spec.priceCrore)}"
                                },
                                enabled = !equipped,
                                onClick = { viewModel.buyOrSelectVehicle(spec.id) },
                                testTag = "garage_buy_equip_btn",
                            )
                        }
                    }

                    // Paint Options
                    item {
                        Text("ROYAL PAINT", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CarPaint.entries.forEach { p ->
                                val selected = carState.paint == p
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) Color(0xFF28200D) else GlassBlack,
                                    border = BorderStroke(1.dp, if (selected) BrightGold else GlassGoldBorder.copy(alpha = 0.4f)),
                                    onClick = { viewModel.applyPaint(spec.id, p) },
                                    modifier = Modifier.testTag("garage_paint_${p.name.lowercase()}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(p.r, p.g, p.b)),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(p.label, style = MaterialTheme.typography.labelSmall, color = ChampagneWhite)
                                    }
                                }
                            }
                        }
                    }

                    // Number Plates
                    item {
                        Text("NUMBER PLATE", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LicensePlate.entries) { plate ->
                                val ownedPlate = saveData.ownedPlates.contains(plate)
                                val activePlate = carState.plate == plate
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (activePlate) Color(0xFF2C230C) else Color(0xFF141720),
                                    border = BorderStroke(1.dp, if (activePlate) BrightGold else GlassGoldBorder.copy(alpha = 0.5f)),
                                    onClick = { viewModel.buyOrApplyPlate(spec.id, plate) },
                                    modifier = Modifier.testTag("garage_plate_${plate.name.lowercase()}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(plate.text, style = MaterialTheme.typography.labelMedium, color = BrightGold)
                                        Text(
                                            text = if (activePlate) "ACTIVE" else if (ownedPlate) "OWNED" else Currency.format(plate.priceCrore),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (ownedPlate) EmeraldVictory else SoftSilver,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 7 Upgrade Stats
                    item {
                        Text("PERFORMANCE UPGRADES", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                    }
                    items(UpgradeStat.entries) { stat ->
                        val lvl = carState.levelOf(stat)
                        val cost = carState.costFor(stat)
                        val maxed = lvl >= stat.maxLevel
                        LuxuryCard(contentPadding = PaddingValues(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(stat.label, style = MaterialTheme.typography.titleMedium, color = ChampagneWhite)
                                        Text("Lv.$lvl/${stat.maxLevel}", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { lvl.toFloat() / stat.maxLevel },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                        color = RoyalGold,
                                        trackColor = Color(0xFF232631),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (maxed || !owned) Color(0xFF232631) else RoyalGold,
                                    onClick = { viewModel.upgradeCarStat(spec.id, stat) },
                                    modifier = Modifier.testTag("garage_upg_${stat.name.lowercase()}"),
                                ) {
                                    Text(
                                        text = if (maxed) "MAX" else Currency.format(cost),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (maxed || !owned) SoftSilver else Color(0xFF06070A),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
