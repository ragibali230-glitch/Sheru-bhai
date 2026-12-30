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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppScreen
import com.example.data.ChapterSpec
import com.example.data.Currency
import com.example.data.DonRank
import com.example.data.MissionType
import com.example.data.SaveData
import com.example.data.StoryData
import com.example.ui.SheruViewModel
import com.example.ui.components.GuardedDrawableImage
import com.example.ui.components.LuxuryCard
import com.example.ui.components.NonGameplayAdBanner
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.RoyalOutlineButton
import com.example.ui.components.RoyalTopBar
import com.example.ui.components.StarRow
import com.example.ui.components.WalletPill
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.GlassBlack
import com.example.ui.theme.GlassGoldBorder
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftSilver
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2300)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .clickable { onFinished() },
    ) {
        GuardedDrawableImage(
            resId = R.drawable.sheru_ref_suv,
            contentDescription = "Sheru Bhai official portrait beside black SUV",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x5506070A), Color(0x2206070A), Color(0xDD06070A), ObsidianBlack),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 38.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "SHERU BHAI",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp, letterSpacing = 4.sp),
                color = BrightGold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "ROYAL EMPIRE",
                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 5.sp),
                color = ChampagneWhite,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.game_subtitle),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                color = RoyalGold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.game_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = SoftSilver,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            RoyalGoldButton(
                text = "ENTER EMPIRE",
                onClick = onFinished,
                modifier = Modifier.widthIn(min = 220.dp),
                testTag = "splash_enter_button",
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    saveData: SaveData,
    viewModel: SheruViewModel,
) {
    val rank = DonRank.forReputation(saveData.reputation)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Subtle vignette so live 3D Sheru Bhai & car shine cleanly in the center!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xCC06070A),
                        0.3f to Color.Transparent,
                        0.62f to Color.Transparent,
                        1f to Color(0xE806070A),
                    ),
                ),
        )

        // Top Bar: Brand, Rank & Wallet + quick lighting / sunglasses toggles
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SHERU BHAI",
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp, letterSpacing = 2.4.sp),
                        color = BrightGold,
                    )
                    Text(
                        text = "${rank.title} • ${saveData.reputation} REP",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftSilver,
                    )
                }
                WalletPill(saveData.walletCrore)
            }
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = GlassBlack,
                    border = BorderStroke(1.dp, GlassGoldBorder),
                    onClick = { viewModel.cycleLighting() },
                    modifier = Modifier.testTag("menu_lighting_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.WbSunny, contentDescription = "Lighting", tint = BrightGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(saveData.selectedLighting.label, style = MaterialTheme.typography.labelSmall, color = ChampagneWhite)
                    }
                }
                IconButton(
                    onClick = { viewModel.toggleSunglasses() },
                    modifier = Modifier.testTag("menu_sunglasses_toggle"),
                ) {
                    Icon(
                        imageVector = if (saveData.sunglassesOn) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = "Toggle aviator sunglasses",
                        tint = BrightGold,
                    )
                }
                Text(
                    text = "Drag to orbit 3D Sheru",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftSilver.copy(alpha = 0.78f),
                )
            }
        }

        // Bottom Command Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RoyalGoldButton(
                text = stringResource(R.string.menu_play),
                icon = Icons.Filled.PlayArrow,
                onClick = { viewModel.navigate(AppScreen.CHAPTER_SELECT) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "menu_play_button",
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RoyalOutlineButton(
                    text = stringResource(R.string.menu_garage),
                    icon = Icons.Filled.DirectionsCar,
                    onClick = { viewModel.navigate(AppScreen.GARAGE) },
                    modifier = Modifier.weight(1f),
                    testTag = "menu_garage_button",
                )
                RoyalOutlineButton(
                    text = stringResource(R.string.menu_auction),
                    icon = Icons.Filled.Gavel,
                    onClick = { viewModel.startFreeAuction() },
                    modifier = Modifier.weight(1f),
                    testTag = "menu_auction_button",
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MenuMiniAction("Profile", Icons.Filled.Person, "menu_profile_btn") { viewModel.navigate(AppScreen.PROFILE) }
                MenuMiniAction("Rank", Icons.Filled.EmojiEvents, "menu_rank_btn") { viewModel.navigate(AppScreen.DON_RANK) }
                MenuMiniAction("Bonus", Icons.Filled.CardGiftcard, "menu_bonus_btn") { viewModel.navigate(AppScreen.DAILY_BONUS) }
                MenuMiniAction("Board", Icons.Filled.Leaderboard, "menu_board_btn") { viewModel.navigate(AppScreen.LEADERBOARD) }
                MenuMiniAction("Config", Icons.Filled.Settings, "menu_settings_btn") { viewModel.navigate(AppScreen.SETTINGS) }
            }
            NonGameplayAdBanner()
        }
    }
}

@Composable
private fun MenuMiniAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = GlassBlack,
        border = BorderStroke(0.8.dp, GlassGoldBorder.copy(alpha = 0.55f)),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .widthIn(min = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = label, tint = BrightGold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = ChampagneWhite, maxLines = 1)
        }
    }
}

@Composable
fun ChapterSelectScreen(
    saveData: SaveData,
    viewModel: SheruViewModel,
) {
    BackHandler { viewModel.goBack() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD06070A))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        RoyalTopBar(
            title = "STORY CHAPTERS",
            subtitle = "5 Chapters • 25 Playable Missions",
            walletCrore = saveData.walletCrore,
            onBack = { viewModel.goBack() },
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(StoryData.chapters) { chapter ->
                ChapterCard(
                    chapter = chapter,
                    unlocked = chapter.number <= saveData.unlockedChapters,
                    saveData = saveData,
                    onClick = { viewModel.selectChapter(chapter.number) },
                )
            }
        }
        NonGameplayAdBanner()
    }
}

@Composable
private fun ChapterCard(
    chapter: ChapterSpec,
    unlocked: Boolean,
    saveData: SaveData,
    onClick: () -> Unit,
) {
    val doneCount = chapter.missions.count { saveData.completedMissions[it.id]?.completed == true }
    val totalStars = chapter.missions.sumOf { saveData.completedMissions[it.id]?.stars ?: 0 }
    LuxuryCard(
        borderColor = if (unlocked) RoyalGold.copy(alpha = 0.72f) else MutedSteel.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_card_${chapter.number}")
            .clickable(enabled = unlocked, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (unlocked) Color(0xFF28200D) else Color(0xFF1A1C24),
                border = BorderStroke(1.dp, if (unlocked) BrightGold else MutedSteel),
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (unlocked) {
                        Text("0${chapter.number}", style = MaterialTheme.typography.headlineLarge, color = BrightGold)
                    } else {
                        Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MutedSteel)
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
                    color = if (unlocked) ChampagneWhite else MutedSteel,
                )
                Text(
                    text = chapter.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftSilver,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$doneCount/5 Missions",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (doneCount == 5) EmeraldVictory else BrightGold,
                    )
                    Text(
                        text = "★ $totalStars/15",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold,
                    )
                    Text(
                        text = "Boss: ${chapter.boss.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonAlert,
                    )
                }
            }
        }
    }
}

@Composable
fun MissionSelectScreen(
    chapterNumber: Int,
    saveData: SaveData,
    viewModel: SheruViewModel,
) {
    BackHandler { viewModel.goBack() }
    val chapter = StoryData.chapters.firstOrNull { it.number == chapterNumber } ?: StoryData.chapters.first()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD06070A))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        RoyalTopBar(
            title = "CH ${chapter.number}: ${chapter.title}",
            subtitle = chapter.subtitle,
            walletCrore = saveData.walletCrore,
            onBack = { viewModel.goBack() },
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(chapter.missions) { m ->
                val prog = saveData.completedMissions[m.id]
                val badgeColor = when (m.type) {
                    MissionType.AUCTION_WAR -> BrightGold
                    MissionType.LUXURY_DRIVING -> Color(0xFF4FC3F7)
                    MissionType.BOSS_BATTLE -> CrimsonAlert
                    MissionType.RESCUE_ACTION -> EmeraldVictory
                }
                LuxuryCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mission_card_${m.id}")
                        .clickable { viewModel.startMission(m) },
                    borderColor = if (prog?.completed == true) EmeraldVictory.copy(alpha = 0.6f) else GlassGoldBorder,
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = badgeColor.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.65f)),
                            ) {
                                Text(
                                    text = m.type.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            StarRow(prog?.stars ?: 0)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${m.numberInChapter}. ${m.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneWhite,
                        )
                        Text(
                            text = m.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftSilver,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Reward: ${Currency.format(m.rewardCrore)} • +${m.rewardRep} REP • ${m.lighting.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold,
                            )
                            Text(
                                text = "PLAY →",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                color = BrightGold,
                            )
                        }
                    }
                }
            }
        }
    }
}
