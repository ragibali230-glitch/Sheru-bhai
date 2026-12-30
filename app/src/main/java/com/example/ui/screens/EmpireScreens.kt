package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AssetRegistry
import com.example.data.Currency
import com.example.data.DonRank
import com.example.data.GraphicsQuality
import com.example.data.LightingPreset
import com.example.data.SaveData
import com.example.data.SheruCostume
import com.example.data.StoryData
import com.example.ui.SheruViewModel
import com.example.ui.components.GuardedDrawableImage
import com.example.ui.components.LuxuryCard
import androidx.compose.foundation.shape.RoundedCornerShape as RoundShape
import androidx.compose.ui.draw.clip as clipMod
import com.example.ui.components.NonGameplayAdBanner
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.RoyalOutlineButton
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.GlassBlack
import com.example.ui.theme.GlassGoldBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftSilver

@Composable
fun ProfileScreen(saveData: SaveData, viewModel: SheruViewModel) {
    BackHandler { viewModel.goBack() }
    val rank = DonRank.forReputation(saveData.reputation)
    val completed = saveData.completedMissions.values.count { it.completed }
    val stars = saveData.completedMissions.values.sumOf { it.stars }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE006070A))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        RoyalTopBar("DON PROFILE", saveData.walletCrore, { viewModel.goBack() }, subtitle = rank.title)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LuxuryCard(borderColor = BrightGold) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SHERU BHAI", style = MaterialTheme.typography.headlineLarge, color = BrightGold)
                        Text("Rank: ${rank.title} • Reputation: ${saveData.reputation}", style = MaterialTheme.typography.titleMedium, color = ChampagneWhite)
                        Text("Net Worth: ${Currency.formatFull(saveData.walletCrore)}", style = MaterialTheme.typography.bodyMedium, color = SoftSilver)
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatPill("Missions", "$completed/25")
                            StatPill("Stars", "★ $stars")
                            StatPill("Auctions", "${saveData.totalAuctionsWon}")
                            StatPill("Rescues", "${saveData.totalRescues}")
                        }
                    }
                }
            }
            item {
                LuxuryCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("OFFICIAL SHERU BHAI REFERENCE GALLERY", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GuardedDrawableImage(
                                resId = R.drawable.sheru_ref_suv,
                                contentDescription = "Sheru Bhai beside black Thar SUV",
                                modifier = Modifier.weight(1f).height(128.dp).clipMod(RoundShape(10.dp)),
                            )
                            GuardedDrawableImage(
                                resId = R.drawable.sheru_ref_walk,
                                contentDescription = "Sheru Bhai royal walk in white three-piece suit",
                                modifier = Modifier.weight(1f).height(128.dp).clipMod(RoundShape(10.dp)),
                            )
                            GuardedDrawableImage(
                                resId = R.drawable.sheru_ref_palace,
                                contentDescription = "Sheru Bhai inside golden palace beside black sedan",
                                modifier = Modifier.weight(1f).height(128.dp).clipMod(RoundShape(10.dp)),
                            )
                        }
                    }
                }
            }
            item {
                LuxuryCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("COSTUME VARIANTS (3D SHOWCASE)", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        SheruCostume.entries.forEach { costume ->
                            RoyalOutlineButton(
                                text = costume.label,
                                onClick = { viewModel.setCostume(costume) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "profile_costume_${costume.name.lowercase()}",
                            )
                        }
                    }
                }
            }
            item {
                LuxuryCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ROYAL TROPHIES (${saveData.trophies.size})", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        saveData.trophies.forEach { t ->
                            Text("♛  $t", style = MaterialTheme.typography.bodyMedium, color = ChampagneWhite)
                        }
                    }
                }
            }
            item {
                LuxuryCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("SHER-O-SHAYARI COLLECTION", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        StoryData.shayariQuotes.forEach { q ->
                            Spacer(Modifier.height(4.dp))
                            Text(q.hindiText, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = ChampagneWhite)
                            Text(q.englishSubtitle, style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = BrightGold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SoftSilver)
    }
}

@Composable
fun DonRankScreen(saveData: SaveData, viewModel: SheruViewModel) {
    BackHandler { viewModel.goBack() }
    val current = DonRank.forReputation(saveData.reputation)
    val next = DonRank.nextRank(current)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE006070A))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        RoyalTopBar("DON RANK", saveData.walletCrore, { viewModel.goBack() }, subtitle = "Current: ${current.title}")
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                LuxuryCard(borderColor = BrightGold) {
                    Column {
                        Text(current.title, style = MaterialTheme.typography.displayMedium, color = BrightGold)
                        Text("${saveData.reputation} Royal Reputation", style = MaterialTheme.typography.bodyLarge, color = ChampagneWhite)
                        if (next != null) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (saveData.reputation.toFloat() / next.minReputation).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = BrightGold,
                                trackColor = Color(0xFF232631),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("Next: ${next.title} (${next.minReputation} REP)", style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                        }
                    }
                }
            }
            items(DonRank.entries) { r ->
                val achieved = saveData.reputation >= r.minReputation
                LuxuryCard(borderColor = if (achieved) EmeraldVictory else GlassGoldBorder.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(r.title, style = MaterialTheme.typography.titleMedium, color = if (achieved) BrightGold else SoftSilver)
                            Text("Requires ${r.minReputation} REP", style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                        }
                        Text(
                            text = if (achieved) "ACHIEVED" else "Bonus ${Currency.format(r.bonusRewardCrore)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (achieved) EmeraldVictory else ChampagneWhite,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyBonusScreen(saveData: SaveData, viewModel: SheruViewModel) {
    BackHandler { viewModel.goBack() }
    val available = viewModel.canClaimDailyBonus()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE006070A))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        RoyalTopBar("DAILY BONUS", saveData.walletCrore, { viewModel.goBack() }, subtitle = "Calendar-locked daily reward")
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LuxuryCard(borderColor = if (available) BrightGold else GlassGoldBorder) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("STREAK DAY ${saveData.dailyStreak.coerceAtLeast(1)}/7", style = MaterialTheme.typography.headlineLarge, color = BrightGold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (available) "Your royal tribute is ready to claim." else "Already claimed today. Return tomorrow!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChampagneWhite,
                    )
                    Spacer(Modifier.height(14.dp))
                    RoyalGoldButton(
                        text = if (available) "CLAIM +${Currency.format(2000L + (saveData.dailyStreak + 1).coerceAtMost(7) * 750L)}" else "CLAIMED TODAY",
                        enabled = available,
                        onClick = { viewModel.claimDailyBonus() },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "daily_claim_btn",
                    )
                }
            }
            for (day in 1..7) {
                val claimed = day <= saveData.dailyStreak
                LuxuryCard(contentPadding = PaddingValues(12.dp), borderColor = if (claimed) EmeraldVictory else GlassGoldBorder.copy(alpha = 0.4f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Day $day Tribute", style = MaterialTheme.typography.titleMedium, color = if (claimed) EmeraldVictory else ChampagneWhite)
                        Text("+${Currency.format(2000L + day * 750L)}", style = MaterialTheme.typography.labelMedium, color = BrightGold)
                    }
                }
            }
        }
        NonGameplayAdBanner()
    }
}

@Composable
fun LeaderboardScreen(saveData: SaveData, viewModel: SheruViewModel) {
    BackHandler { viewModel.goBack() }
    val entries = remember(saveData.walletCrore, saveData.reputation) { viewModel.buildLocalLeaderboard() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE006070A))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        RoyalTopBar("LEADERBOARD", saveData.walletCrore, { viewModel.goBack() }, subtitle = stringResource(R.string.local_leaderboard_notice))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF281F0C),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "DEMO / LOCAL RANKING — Rival scores are local benchmarks, not an online server.",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrightGold,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
            items(entries) { e ->
                LuxuryCard(borderColor = if (e.isPlayer) BrightGold else GlassGoldBorder.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("#${e.rank}", style = MaterialTheme.typography.headlineLarge, color = BrightGold)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(e.name, style = MaterialTheme.typography.titleMedium, color = if (e.isPlayer) BrightGold else ChampagneWhite)
                                Text("${e.title} • ${e.reputation} REP", style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                            }
                        }
                        Text(Currency.format(e.netWorthCrore), style = MaterialTheme.typography.labelMedium, color = EmeraldVictory)
                    }
                }
            }
        }
        NonGameplayAdBanner()
    }
}

@Composable
fun SettingsScreen(saveData: SaveData, viewModel: SheruViewModel) {
    BackHandler { viewModel.goBack() }
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE006070A))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        RoyalTopBar("SETTINGS", saveData.walletCrore, { viewModel.goBack() }, subtitle = "Graphics, Lighting, Audio & Registry")
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LuxuryCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ENVIRONMENT LIGHTING", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            LightingPreset.entries.forEach { preset ->
                                val active = saveData.selectedLighting == preset
                                Surface(
                                    modifier = Modifier.weight(1f).testTag("settings_light_${preset.name.lowercase()}"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) RoyalGold else GlassBlack,
                                    border = BorderStroke(1.dp, if (active) BrightGold else GlassGoldBorder),
                                    onClick = { viewModel.setLighting(preset) },
                                ) {
                                    Text(
                                        text = preset.label.split(" ").first(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = if (active) Color(0xFF06070A) else ChampagneWhite,
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                LuxuryCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("GRAPHICS QUALITY", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            GraphicsQuality.entries.forEach { q ->
                                val active = saveData.graphicsQuality == q
                                Surface(
                                    modifier = Modifier.weight(1f).testTag("settings_gfx_${q.name.lowercase()}"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) RoyalGold else GlassBlack,
                                    border = BorderStroke(1.dp, if (active) BrightGold else GlassGoldBorder),
                                    onClick = { viewModel.setGraphicsQuality(q) },
                                ) {
                                    Text(
                                        text = q.label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                        color = if (active) Color(0xFF06070A) else ChampagneWhite,
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Camera Shake", style = MaterialTheme.typography.bodyLarge, color = ChampagneWhite)
                            Switch(
                                checked = saveData.cameraShakeEnabled,
                                onCheckedChange = { viewModel.setCameraShake(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = RoyalGold),
                            )
                        }
                    }
                }
            }
            item {
                LuxuryCard {
                    val a = saveData.audio
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("AUDIO MIXER", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        AudioSliderRow("Master", a.masterVolume) { viewModel.updateAudio(a.copy(masterVolume = it)) }
                        AudioSliderRow("Music", a.musicVolume) { viewModel.updateAudio(a.copy(musicVolume = it)) }
                        AudioSliderRow("Effects", a.sfxVolume) { viewModel.updateAudio(a.copy(sfxVolume = it)) }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Mute All Audio", style = MaterialTheme.typography.bodyLarge, color = ChampagneWhite)
                            Switch(checked = a.muted, onCheckedChange = { viewModel.updateAudio(a.copy(muted = it)) }, colors = SwitchDefaults.colors(checkedTrackColor = CrimsonAlert))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Hindi Dialogue Voice", style = MaterialTheme.typography.bodyLarge, color = ChampagneWhite)
                            Switch(checked = a.voiceEnabled, onCheckedChange = { viewModel.updateAudio(a.copy(voiceEnabled = it)) }, colors = SwitchDefaults.colors(checkedTrackColor = RoyalGold))
                        }
                    }
                }
            }
            item {
                LuxuryCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("3D ASSET REGISTRY (GLB/GLTF READY)", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        Text(stringResource(R.string.asset_registry_note), style = MaterialTheme.typography.bodyMedium, color = SoftSilver)
                        Spacer(Modifier.height(4.dp))
                        AssetRegistry.entries.take(4).forEach { e ->
                            Text("• ${e.displayName} → ${e.targetGlbPath}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = ChampagneWhite)
                        }
                    }
                }
            }
            item {
                if (!confirmReset) {
                    RoyalOutlineButton(
                        text = "RESET ALL PROGRESS",
                        onClick = { confirmReset = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_reset_btn",
                    )
                } else {
                    RoyalGoldButton(
                        text = "CONFIRM RESET SAVE",
                        onClick = {
                            viewModel.resetProgress()
                            confirmReset = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "settings_confirm_reset_btn",
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioSliderRow(label: String, value: Float, onChanged: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = ChampagneWhite)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = BrightGold)
        }
        Slider(
            value = value,
            onValueChange = onChanged,
            colors = SliderDefaults.colors(thumbColor = BrightGold, activeTrackColor = RoyalGold),
        )
    }
}
