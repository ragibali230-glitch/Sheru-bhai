package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.audio.AudioManager
import com.example.data.AppScreen
import com.example.data.AuctionLot
import com.example.data.AudioSettings
import com.example.data.CarPaint
import com.example.data.CarUpgradeState
import com.example.data.Currency
import com.example.data.DonRank
import com.example.data.GraphicsQuality
import com.example.data.LeaderboardEntry
import com.example.data.LicensePlate
import com.example.data.LightingPreset
import com.example.data.MissionProgress
import com.example.data.MissionResult
import com.example.data.MissionSpec
import com.example.data.SaveData
import com.example.data.SheruCostume
import com.example.data.StoryData
import com.example.data.UpgradeStat
import com.example.engine.GameEngine
import com.example.engine.InputManager
import com.example.storage.SaveManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SheruViewModel(application: Application) : AndroidViewModel(application) {
    private val saveManager = SaveManager(application)
    val audioManager = AudioManager(application)
    val inputManager = InputManager()
    val engine = GameEngine(inputManager, audioManager)

    private val _saveData = MutableStateFlow(saveManager.load())
    val saveData: StateFlow<SaveData> = _saveData.asStateFlow()

    private val _screen = MutableStateFlow(AppScreen.SPLASH)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _selectedChapter = MutableStateFlow(1)
    val selectedChapter: StateFlow<Int> = _selectedChapter.asStateFlow()

    private val _activeMission = MutableStateFlow(StoryData.chapters.first().missions.first())
    val activeMission: StateFlow<MissionSpec> = _activeMission.asStateFlow()

    private val _lastResult = MutableStateFlow<MissionResult?>(null)
    val lastResult: StateFlow<MissionResult?> = _lastResult.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _garageVehicleId = MutableStateFlow(_saveData.value.selectedVehicleId)
    val garageVehicleId: StateFlow<String> = _garageVehicleId.asStateFlow()

    init {
        val sd = _saveData.value
        engine.lightingPreset = sd.selectedLighting
        engine.graphicsQuality = sd.graphicsQuality
        engine.cameraShakeEnabled = sd.cameraShakeEnabled
        engine.sunglassesOn = sd.sunglassesOn
        engine.showcaseVehicle = StoryData.findVehicle(sd.selectedVehicleId)
        engine.showcasePaint = (sd.carStates[sd.selectedVehicleId] ?: CarUpgradeState()).paint
        audioManager.updateSettings(sd.audio)
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    private fun updateSave(transform: (SaveData) -> SaveData) {
        val next = transform(_saveData.value)
        _saveData.value = next
        saveManager.save(next)
    }

    fun unlockAudio() {
        audioManager.unlock()
    }

    fun navigate(target: AppScreen) {
        audioManager.unlock()
        audioManager.playClick()
        if (target == AppScreen.MAIN_MENU) {
            engine.enterMenuShowcase()
            syncShowcase()
        } else if (target == AppScreen.GARAGE) {
            _garageVehicleId.value = _saveData.value.selectedVehicleId
            engine.enterGarageShowroom()
            syncGaragePreview(_garageVehicleId.value)
        }
        _screen.value = target
    }

    fun goBack() {
        audioManager.playClick()
        when (_screen.value) {
            AppScreen.MISSION_SELECT -> _screen.value = AppScreen.CHAPTER_SELECT
            AppScreen.GAMEPLAY, AppScreen.AUCTION -> {
                engine.paused = false
                engine.enterMenuShowcase()
                syncShowcase()
                _screen.value = AppScreen.MAIN_MENU
            }
            AppScreen.SPLASH, AppScreen.MAIN_MENU -> Unit
            else -> {
                engine.enterMenuShowcase()
                syncShowcase()
                _screen.value = AppScreen.MAIN_MENU
            }
        }
    }

    fun selectChapter(chapterNum: Int) {
        audioManager.playClick()
        _selectedChapter.value = chapterNum
        _screen.value = AppScreen.MISSION_SELECT
    }

    fun openDriveMode() {
        audioManager.unlock()
        audioManager.playHorn()
        _screen.value = AppScreen.DRIVE
    }

    fun awardDriveCheckpoint(crore: Long) {
        updateSave { s -> s.copy(walletCrore = s.walletCrore + crore, reputation = s.reputation + 15) }
    }

    fun recordActionMissionResult(result: MissionResult, bonusDiamonds: Int = 0) {
        val m = result.mission
        updateSave { s ->
            val prev = s.completedMissions[m.id]
            val newStars = maxOf(prev?.stars ?: 0, result.stars)
            val newBest = if (prev == null || prev.bestTimeSec == 0) result.elapsedSec else minOf(prev.bestTimeSec, result.elapsedSec)
            val updatedMap = s.completedMissions.toMutableMap()
            updatedMap[m.id] = MissionProgress(
                completed = prev?.completed == true || result.victory,
                stars = newStars,
                bestTimeSec = newBest,
            )
            val chCompleted = updatedMap.count { (id, prog) -> id.startsWith("c${m.chapter}") && prog.completed }
            val nextUnlocked = if (result.victory && (m.numberInChapter == 5 || chCompleted >= 3)) {
                maxOf(s.unlockedChapters, (m.chapter + 1).coerceAtMost(5))
            } else s.unlockedChapters
            s.copy(
                walletCrore = (s.walletCrore + result.earnedCrore).coerceAtLeast(0L),
                diamonds = s.diamonds + if (result.victory) bonusDiamonds else 0,
                reputation = s.reputation + result.earnedRep,
                unlockedChapters = nextUnlocked,
                completedMissions = updatedMap,
                totalEnemiesDefeated = s.totalEnemiesDefeated + if (result.victory) m.enemyCount else 0,
                totalRescues = s.totalRescues + if (result.victory && m.hasRescueObjective) 1 else 0,
            )
        }
    }

    fun startMission(mission: MissionSpec) {
        audioManager.unlock()
        audioManager.playClick()
        _activeMission.value = mission
        when (mission.type) {
            com.example.data.MissionType.AUCTION_WAR -> {
                val lot = StoryData.findLot(mission.auctionLotId)
                startFreeAuction(lot)
            }
            com.example.data.MissionType.LUXURY_DRIVING -> {
                _screen.value = AppScreen.DRIVE
            }
            else -> {
                _screen.value = AppScreen.GAMEPLAY
            }
        }
    }

    fun startFreeAuction(lot: AuctionLot = StoryData.auctionLots.last()) {
        audioManager.unlock()
        audioManager.playClick()
        engine.startFreeAuction(
            lot = lot,
            walletProvider = { _saveData.value.walletCrore },
            onComplete = { won, paidCrore, finishedLot ->
                if (won) {
                    updateSave { s ->
                        s.copy(
                            walletCrore = (s.walletCrore - paidCrore).coerceAtLeast(0L),
                            diamonds = s.diamonds + 40,
                            reputation = s.reputation + 150,
                            totalAuctionsWon = s.totalAuctionsWon + 1,
                            trophies = s.trophies + finishedLot.title,
                        )
                    }
                    showToast("WON ${finishedLot.title}! Paid ${Currency.format(paidCrore)} (+40 ◆)")
                } else {
                    showToast("Outbid on ${finishedLot.title}. Try again!")
                }
            },
        )
        _screen.value = AppScreen.AUCTION
    }

    fun placeBid(incrementCrore: Long, allIn: Boolean = false) {
        audioManager.unlock()
        val msg = engine.auction.placePlayerBid(incrementCrore, allIn)
        if (msg != null) showToast(msg)
    }

    private fun applyMissionResult(result: MissionResult) {
        val m = result.mission
        updateSave { s ->
            val prev = s.completedMissions[m.id]
            val newStars = maxOf(prev?.stars ?: 0, result.stars)
            val newBest = if (prev == null || prev.bestTimeSec == 0) result.elapsedSec else minOf(prev.bestTimeSec, result.elapsedSec)
            val updatedMap = s.completedMissions.toMutableMap()
            updatedMap[m.id] = MissionProgress(
                completed = prev?.completed == true || result.victory,
                stars = newStars,
                bestTimeSec = newBest,
            )

            // Unlock next chapter when chapter's 5th mission completes or 3 missions done
            val chCompleted = updatedMap.count { (id, prog) -> id.startsWith("c${m.chapter}") && prog.completed }
            val nextUnlocked = if (result.victory && (m.numberInChapter == 5 || chCompleted >= 3)) {
                maxOf(s.unlockedChapters, (m.chapter + 1).coerceAtMost(5))
            } else {
                s.unlockedChapters
            }

            val newTrophies = s.trophies.toMutableSet()
            if (result.victory && m.numberInChapter == 5) {
                newTrophies.add("Chapter ${m.chapter} Sovereign")
            }
            if (result.victory && m.id == "c5m2") newTrophies.add("The Royal Crown")
            if (result.victory && m.hasRescueObjective) newTrophies.add("Prince Rescued")

            s.copy(
                walletCrore = (s.walletCrore + result.earnedCrore).coerceAtLeast(0L),
                reputation = s.reputation + result.earnedRep,
                unlockedChapters = nextUnlocked,
                completedMissions = updatedMap,
                trophies = newTrophies,
                totalAuctionsWon = s.totalAuctionsWon + if (result.victory && m.type == com.example.data.MissionType.AUCTION_WAR) 1 else 0,
                totalRescues = s.totalRescues + if (result.victory && m.hasRescueObjective) 1 else 0,
                totalEnemiesDefeated = s.totalEnemiesDefeated + if (result.victory) m.enemyCount else 0,
            )
        }
        _lastResult.value = result
        _screen.value = AppScreen.MISSION_RESULT
    }

    fun togglePause() {
        engine.paused = !engine.paused
        audioManager.playClick()
    }

    fun toggleSunglasses() {
        audioManager.playClick()
        val next = !_saveData.value.sunglassesOn
        engine.sunglassesOn = next
        updateSave { it.copy(sunglassesOn = next) }
    }

    fun cycleLighting() {
        audioManager.playClick()
        val vals = LightingPreset.entries
        val next = vals[(vals.indexOf(_saveData.value.selectedLighting) + 1) % vals.size]
        setLighting(next)
    }

    fun setLighting(preset: LightingPreset) {
        engine.lightingPreset = preset
        updateSave { it.copy(selectedLighting = preset) }
        showToast("Lighting: ${preset.label}")
    }

    fun setGraphicsQuality(q: GraphicsQuality) {
        engine.graphicsQuality = q
        updateSave { it.copy(graphicsQuality = q) }
        audioManager.playClick()
    }

    fun setCameraShake(enabled: Boolean) {
        engine.cameraShakeEnabled = enabled
        updateSave { it.copy(cameraShakeEnabled = enabled) }
    }

    fun updateAudio(settings: AudioSettings) {
        audioManager.updateSettings(settings)
        updateSave { it.copy(audio = settings) }
    }

    fun setCostume(costume: SheruCostume) {
        engine.showcaseCostume = costume
        audioManager.playClick()
        showToast("Suit: ${costume.label}")
    }

    // Garage actions
    fun previewVehicle(vehicleId: String) {
        audioManager.playClick()
        _garageVehicleId.value = vehicleId
        syncGaragePreview(vehicleId)
    }

    private fun syncGaragePreview(vehicleId: String) {
        val spec = StoryData.findVehicle(vehicleId)
        val st = _saveData.value.carStates[vehicleId] ?: CarUpgradeState(paint = spec.defaultPaint)
        engine.showcaseVehicle = spec
        engine.showcasePaint = st.paint
    }

    private fun syncShowcase() {
        syncGaragePreview(_saveData.value.selectedVehicleId)
    }

    fun buyOrSelectVehicle(vehicleId: String) {
        val spec = StoryData.findVehicle(vehicleId)
        val sd = _saveData.value
        if (sd.ownedVehicles.contains(vehicleId)) {
            updateSave { it.copy(selectedVehicleId = vehicleId) }
            syncGaragePreview(vehicleId)
            audioManager.playClick()
            showToast("${spec.name} equipped!")
            return
        }
        if (sd.unlockedChapters < spec.unlockChapter) {
            showToast("Unlock Chapter ${spec.unlockChapter} first!")
            return
        }
        if (sd.walletCrore < spec.priceCrore) {
            showToast("Need ${Currency.format(spec.priceCrore)} to purchase!")
            return
        }
        updateSave { s ->
            val newStates = s.carStates.toMutableMap()
            newStates.putIfAbsent(vehicleId, CarUpgradeState(paint = spec.defaultPaint))
            s.copy(
                walletCrore = s.walletCrore - spec.priceCrore,
                ownedVehicles = s.ownedVehicles + vehicleId,
                selectedVehicleId = vehicleId,
                carStates = newStates,
            )
        }
        syncGaragePreview(vehicleId)
        audioManager.playVictoryFanfare()
        showToast("Purchased ${spec.name}!")
    }

    fun applyPaint(vehicleId: String, paint: CarPaint) {
        val sd = _saveData.value
        if (!sd.ownedVehicles.contains(vehicleId)) {
            engine.showcasePaint = paint
            return
        }
        updateSave { s ->
            val cur = s.carStates[vehicleId] ?: CarUpgradeState()
            val newMap = s.carStates.toMutableMap()
            newMap[vehicleId] = cur.copy(paint = paint)
            s.copy(carStates = newMap)
        }
        engine.showcasePaint = paint
        audioManager.playClick()
    }

    fun buyOrApplyPlate(vehicleId: String, plate: LicensePlate) {
        val sd = _saveData.value
        if (!sd.ownedVehicles.contains(vehicleId)) {
            showToast("Purchase vehicle first!")
            return
        }
        if (!sd.ownedPlates.contains(plate)) {
            if (sd.walletCrore < plate.priceCrore) {
                showToast("Need ${Currency.format(plate.priceCrore)} for ${plate.text}")
                return
            }
            updateSave { s ->
                val cur = s.carStates[vehicleId] ?: CarUpgradeState()
                val newMap = s.carStates.toMutableMap()
                newMap[vehicleId] = cur.copy(plate = plate)
                s.copy(
                    walletCrore = s.walletCrore - plate.priceCrore,
                    ownedPlates = s.ownedPlates + plate,
                    carStates = newMap,
                )
            }
            audioManager.playPickup()
            showToast("Plate ${plate.text} fitted!")
        } else {
            updateSave { s ->
                val cur = s.carStates[vehicleId] ?: CarUpgradeState()
                val newMap = s.carStates.toMutableMap()
                newMap[vehicleId] = cur.copy(plate = plate)
                s.copy(carStates = newMap)
            }
            audioManager.playClick()
        }
    }

    fun upgradeCarStat(vehicleId: String, stat: UpgradeStat) {
        val sd = _saveData.value
        if (!sd.ownedVehicles.contains(vehicleId)) {
            showToast("Own vehicle to upgrade!")
            return
        }
        val cur = sd.carStates[vehicleId] ?: CarUpgradeState()
        val lvl = cur.levelOf(stat)
        if (lvl >= stat.maxLevel) {
            showToast("${stat.label} already MAX!")
            return
        }
        val cost = cur.costFor(stat)
        if (sd.walletCrore < cost) {
            showToast("Need ${Currency.format(cost)} for ${stat.label} Lv.${lvl + 1}")
            return
        }
        updateSave { s ->
            val old = s.carStates[vehicleId] ?: CarUpgradeState()
            val levels = old.levels.toMutableMap()
            levels[stat] = lvl + 1
            val newMap = s.carStates.toMutableMap()
            newMap[vehicleId] = old.copy(levels = levels)
            s.copy(
                walletCrore = s.walletCrore - cost,
                carStates = newMap,
            )
        }
        audioManager.playPickup()
        showToast("${stat.label} upgraded to Lv.${lvl + 1}!")
    }

    fun canClaimDailyBonus(): Boolean = _saveData.value.lastDailyBonusDate != saveManager.todayKey()

    fun claimDailyBonus() {
        val today = saveManager.todayKey()
        if (_saveData.value.lastDailyBonusDate == today) {
            showToast("Already claimed today! Come back tomorrow.")
            return
        }
        val streak = (_saveData.value.dailyStreak + 1).coerceAtMost(7)
        val bonus = 2_000L + streak * 750L
        updateSave { s ->
            s.copy(
                walletCrore = s.walletCrore + bonus,
                diamonds = s.diamonds + 50,
                reputation = s.reputation + 60,
                lastDailyBonusDate = today,
                dailyStreak = streak,
            )
        }
        audioManager.playVictoryFanfare()
        showToast("Claimed Day $streak Bonus: +${Currency.formatRupeeCr(bonus)} & +50 ◆!")
    }

    fun buildLocalLeaderboard(): List<LeaderboardEntry> {
        val sd = _saveData.value
        val rank = DonRank.forReputation(sd.reputation)
        val raw = listOf(
            LeaderboardEntry(0, "Black Panther", "Syndicate Phantom", 145_000L, 3_600),
            LeaderboardEntry(0, "Black Tiger", "Highway Titan", 92_000L, 2_450),
            LeaderboardEntry(0, "Chhote Boss", "Auction Baron", 68_000L, 1_800),
            LeaderboardEntry(0, "Vikram Singh", "Vault Collector", 29_000L, 780),
            LeaderboardEntry(0, "Sheru Bhai (You)", rank.title, sd.walletCrore, sd.reputation, isPlayer = true),
        ).sortedByDescending { it.netWorthCrore + it.reputation * 10L }
        return raw.mapIndexed { i, e -> e.copy(rank = i + 1) }
    }

    fun resetProgress() {
        val fresh = saveManager.reset()
        _saveData.value = fresh
        engine.lightingPreset = fresh.selectedLighting
        engine.graphicsQuality = fresh.graphicsQuality
        engine.sunglassesOn = fresh.sunglassesOn
        audioManager.updateSettings(fresh.audio)
        syncShowcase()
        showToast("Progress reset to defaults.")
    }

    override fun onCleared() {
        super.onCleared()
        engine.dispose()
        audioManager.release()
    }
}
