package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Currency
import com.example.data.HudSnapshot
import com.example.data.SaveData
import com.example.ui.SheruViewModel
import com.example.ui.components.LuxuryCard
import com.example.ui.components.RoyalGoldButton
import com.example.ui.components.RoyalOutlineButton
import com.example.ui.components.RoyalTopBar
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldVictory
import com.example.ui.theme.GlassBlack
import com.example.ui.theme.GlassGoldBorder
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SoftSilver

@Composable
fun AuctionScreen(
    hud: HudSnapshot,
    saveData: SaveData,
    viewModel: SheruViewModel,
) {
    BackHandler { viewModel.goBack() }

    // Advance auction simulation cleanly at ~20Hz without needing GLSurfaceView
    var liveAuction by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(viewModel.engine.auction.snapshot()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!viewModel.engine.auction.isActive) {
            viewModel.startFreeAuction()
        }
        while (true) {
            kotlinx.coroutines.delay(50)
            viewModel.engine.auction.update(0.05f)
            liveAuction = viewModel.engine.auction.snapshot()
        }
    }
    val snap = liveAuction ?: hud.auction

    Box(modifier = Modifier.fillMaxSize()) {
        com.example.ui.components.CinematicBackdrop(
            resId = com.example.R.drawable.img_royal_auction_1798597331842,
            contentDescription = "Underground billionaire royal auction hall",
            showSunFlare = true,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xBB06070A),
                        0.32f to Color(0x2206070A),
                        0.55f to Color(0x4406070A),
                        1f to Color(0xEE06070A),
                    ),
                )
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            RoyalTopBar(
                title = "BILLIONAIRE AUCTION",
                subtitle = snap?.lot?.title ?: "Royal Showcase",
                walletCrore = saveData.walletCrore,
                onBack = { viewModel.goBack() },
            )

            if (snap != null) {
                // Current Lot + Highest Bid + Gavel Countdown
                LuxuryCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    borderColor = if (snap.isPlayerLeading) EmeraldVictory else RoyalGold,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(snap.phase.replace("_", " "), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (snap.phase == "SOLD") EmeraldVictory else BrightGold)
                            Text(Currency.format(snap.currentBidCrore), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp), color = ChampagneWhite)
                            Text("Leader: ${snap.currentLeader}", style = MaterialTheme.typography.bodyMedium, color = if (snap.isPlayerLeading) EmeraldVictory else SoftSilver)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1F160A),
                            border = BorderStroke(1.dp, if (snap.countdownSec <= 4f) CrimsonAlert else BrightGold),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("${snap.countdownSec.toInt()}s", style = MaterialTheme.typography.headlineLarge, color = if (snap.countdownSec <= 4f) CrimsonAlert else BrightGold)
                                Text("ROUND ${snap.round}", style = MaterialTheme.typography.labelSmall, color = SoftSilver)
                            }
                        }
                    }
                }

                // Clear space in the middle so the live 3D auction stage, spinning Crown & bosses shine!
                Spacer(Modifier.weight(1f))

                // Rival Bosses Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    snap.rivals.forEach { r ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = GlassBlack,
                            border = BorderStroke(0.8.dp, if (r.active) GlassGoldBorder else Color(0xFF2D303A)),
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(r.villain.displayName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (r.active) ChampagneWhite else SoftSilver, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(Currency.format(r.balanceCrore), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = BrightGold, maxLines = 1)
                                Text(r.lastAction, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = AmberWarning, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Compact Bid History
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .padding(horizontal = 14.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = GlassBlack,
                    border = BorderStroke(0.8.dp, GlassGoldBorder.copy(alpha = 0.5f)),
                ) {
                    LazyColumn(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        items(snap.history.take(4)) { entry ->
                            Text("• $entry", style = MaterialTheme.typography.labelSmall, color = SoftSilver, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Fictional currency conversion rule note
                Text(
                    text = "Scale: 1 AK$ = 10,000 CR • 1T AK$ = 100,000 CR (Fictional Arab-Kharab $)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = SoftSilver,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )

                Spacer(Modifier.height(8.dp))

                // Bidding Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RoyalOutlineButton(
                            text = "+100 CRORE",
                            onClick = { viewModel.placeBid(Currency.HUNDRED_CRORE) },
                            modifier = Modifier.weight(1f),
                            testTag = "bid_100cr_btn",
                        )
                        RoyalOutlineButton(
                            text = "+1 ARAB-KHARAB",
                            onClick = { viewModel.placeBid(Currency.ONE_ARAB_KHARAB) },
                            modifier = Modifier.weight(1f),
                            testTag = "bid_1ak_btn",
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RoyalOutlineButton(
                            text = "+1 TRILLION",
                            onClick = { viewModel.placeBid(Currency.ONE_TRILLION) },
                            modifier = Modifier.weight(1f),
                            testTag = "bid_1t_btn",
                        )
                        RoyalGoldButton(
                            text = "ALL-IN",
                            onClick = { viewModel.placeBid(0L, allIn = true) },
                            modifier = Modifier.weight(1f),
                            enabled = saveData.walletCrore > snap.currentBidCrore && snap.phase != "SOLD" && snap.phase != "LOST",
                            testTag = "bid_allin_btn",
                        )
                    }
                    if (snap.phase == "SOLD" || snap.phase == "LOST") {
                        RoyalGoldButton(
                            text = "NEW ROYAL AUCTION",
                            onClick = { viewModel.startFreeAuction() },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "auction_new_btn",
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(48.dp))
                RoyalGoldButton(
                    text = "START ROYAL CROWN AUCTION",
                    onClick = { viewModel.startFreeAuction() },
                    modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
                )
            }
        }
    }
    }
}
