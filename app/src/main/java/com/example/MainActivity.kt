package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppScreen
import com.example.ui.SheruViewModel
import com.example.ui.screens.AuctionScreen
import com.example.ui.screens.ChapterSelectScreen
import com.example.ui.screens.CinematicActionScreen
import com.example.ui.screens.CinematicDriveScreen
import com.example.ui.screens.CinematicLobbyScreen
import com.example.ui.screens.DailyBonusScreen
import com.example.ui.screens.DonRankScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MissionResultScreen
import com.example.ui.screens.MissionSelectScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BrightGold
import com.example.ui.theme.GlassGoldBorder
import com.example.ui.theme.SheruEmpireTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SheruEmpireTheme {
                SheruEmpireApp()
            }
        }
    }
}

@Composable
fun SheruEmpireApp(vm: SheruViewModel = viewModel()) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val saveData by vm.saveData.collectAsStateWithLifecycle()
    val hud by vm.engine.hudState.collectAsStateWithLifecycle()
    val selectedChapter by vm.selectedChapter.collectAsStateWithLifecycle()
    val activeMission by vm.activeMission.collectAsStateWithLifecycle()
    val garageVehicleId by vm.garageVehicleId.collectAsStateWithLifecycle()
    val lastResult by vm.lastResult.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(2400)
            vm.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // High-resolution cinematic interactive scenes replace all blocky primitive 3D meshes!
        when (screen) {
            AppScreen.SPLASH -> SplashScreen(
                onFinished = { vm.navigate(AppScreen.MAIN_MENU) },
            )
            AppScreen.MAIN_MENU -> CinematicLobbyScreen(saveData, vm)
            AppScreen.CHAPTER_SELECT -> ChapterSelectScreen(saveData, vm)
            AppScreen.MISSION_SELECT -> MissionSelectScreen(selectedChapter, saveData, vm)
            AppScreen.GAMEPLAY -> CinematicActionScreen(activeMission, saveData, vm)
            AppScreen.DRIVE -> CinematicDriveScreen(saveData, vm)
            AppScreen.AUCTION -> AuctionScreen(hud, saveData, vm)
            AppScreen.GARAGE -> GarageScreen(saveData, garageVehicleId, vm)
            AppScreen.PROFILE -> ProfileScreen(saveData, vm)
            AppScreen.DON_RANK -> DonRankScreen(saveData, vm)
            AppScreen.DAILY_BONUS -> DailyBonusScreen(saveData, vm)
            AppScreen.LEADERBOARD -> LeaderboardScreen(saveData, vm)
            AppScreen.SETTINGS -> SettingsScreen(saveData, vm)
            AppScreen.MISSION_RESULT -> lastResult?.let {
                MissionResultScreen(it, vm)
            } ?: CinematicLobbyScreen(saveData, vm)
        }

        // Luxury floating notification toast
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = 20.dp, end = 20.dp),
        ) {
            toast?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xEE14120B),
                    border = BorderStroke(1.dp, GlassGoldBorder),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = BrightGold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}
