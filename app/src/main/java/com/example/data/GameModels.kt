package com.example.data

import androidx.compose.runtime.Immutable

/**
 * Currency: ARAB-KHARAB DOLLARS stored cleanly as integer units of CRORE (1L = 1 Crore).
 * Conversion Rules (fictional game economy):
 * - 1 Crore = 1 unit
 * - 100 Crore = 100 units (1 Billion fictional scale)
 * - 1 Arab-Kharab = 10,000 units (100 Billion fictional scale)
 * - 1 Trillion = 100,000 units (1,000 Billion fictional scale)
 */
object Currency {
    const val ONE_CRORE = 1L
    const val HUNDRED_CRORE = 100L
    const val ONE_ARAB_KHARAB = 10_000L
    const val ONE_TRILLION = 100_000L

    fun format(croreUnits: Long): String {
        val abs = kotlin.math.abs(croreUnits)
        val sign = if (croreUnits < 0) "-" else ""
        return when {
            abs >= ONE_TRILLION -> {
                val t = croreUnits.toDouble() / ONE_TRILLION
                if (t % 1.0 == 0.0) "$sign${t.toLong()}T AK$" else "${sign}${"%.2f".format(t)}T AK$"
            }
            abs >= ONE_ARAB_KHARAB -> {
                val ak = croreUnits.toDouble() / ONE_ARAB_KHARAB
                if (ak % 1.0 == 0.0) "$sign${ak.toLong()} AK$" else "${sign}${"%.2f".format(ak)} AK$"
            }
            else -> "$sign$abs CR"
        }
    }

    fun formatRupeeCr(croreUnits: Long): String {
        val abs = kotlin.math.abs(croreUnits)
        val sign = if (croreUnits < 0) "-" else ""
        return when {
            abs >= ONE_TRILLION -> "${sign}₹${"%.2f".format(croreUnits.toDouble() / ONE_TRILLION)}T AK$"
            abs >= ONE_ARAB_KHARAB -> "${sign}₹${"%.2f".format(croreUnits.toDouble() / ONE_ARAB_KHARAB)} AK$"
            else -> "${sign}₹${"%,d".format(croreUnits)} Cr"
        }
    }

    fun formatFull(croreUnits: Long): String {
        return when {
            croreUnits >= ONE_TRILLION -> "${"%.2f".format(croreUnits.toDouble() / ONE_TRILLION)} TRILLION ($croreUnits CR)"
            croreUnits >= ONE_ARAB_KHARAB -> "${"%.2f".format(croreUnits.toDouble() / ONE_ARAB_KHARAB)} ARAB-KHARAB ($croreUnits CR)"
            else -> "$croreUnits CRORE"
        }
    }
}

enum class AppScreen {
    SPLASH,
    MAIN_MENU,
    CHAPTER_SELECT,
    MISSION_SELECT,
    GAMEPLAY,
    DRIVE,
    GARAGE,
    AUCTION,
    PROFILE,
    DON_RANK,
    DAILY_BONUS,
    LEADERBOARD,
    SETTINGS,
    MISSION_RESULT,
}

enum class SceneMode {
    MENU_SHOWCASE,
    CITY_ACTION,
    CITY_DRIVING,
    AUCTION_HALL,
    GARAGE_SHOWROOM,
    CUTSCENE_ROYAL,
}

enum class LightingPreset(val label: String) {
    DAYLIGHT("Daylight"),
    GOLDEN_HOUR("Golden Hour"),
    NIGHT("Night"),
    RAIN("Rain"),
}

enum class GraphicsQuality(val label: String, val renderScale: Float, val rainCount: Int, val cityDetail: Int) {
    LOW("Low", 0.68f, 45, 1),
    MEDIUM("Medium", 0.85f, 95, 2),
    HIGH("High", 1.0f, 160, 3),
}

enum class SheruCostume(val label: String) {
    DEFAULT("Classic White Don"),
    ROYAL_AUCTION("Royal Auction"),
    CITY_ACTION("City Action"),
    DRIVING("Luxury Driver"),
    FINAL_CHAPTER("Golden Sovereign"),
}

enum class VillainType(val displayName: String, val shortTitle: String) {
    BLACK_PANTHER("Black Panther", "Underground Strategist"),
    BLACK_TIGER("Black Tiger", "Highway Enforcer"),
    CHHOTE_BOSS("Chhote Boss", "Auction Trickster"),
}

enum class MissionType(val label: String) {
    RESCUE_ACTION("Rescue & Action"),
    LUXURY_DRIVING("Luxury Driving"),
    AUCTION_WAR("Billionaire Auction"),
    BOSS_BATTLE("Boss Showdown"),
}

enum class DonRank(
    val title: String,
    val minReputation: Int,
    val bonusRewardCrore: Long,
) {
    ROOKIE_DON("ROOKIE DON", 0, 500L),
    STREET_DON("STREET DON", 300, 2_000L),
    CITY_DON("CITY DON", 900, 10_000L),
    ROYAL_DON("ROYAL DON", 2_000, 50_000L),
    EMPIRE_KING("EMPIRE KING", 3_500, 150_000L);

    companion object {
        fun forReputation(rep: Int): DonRank =
            entries.lastOrNull { rep >= it.minReputation } ?: ROOKIE_DON

        fun nextRank(current: DonRank): DonRank? {
            val idx = entries.indexOf(current)
            return if (idx in 0 until entries.lastIndex) entries[idx + 1] else null
        }
    }
}

enum class CarPaint(val label: String, val r: Float, val g: Float, val b: Float, val specPower: Float) {
    ROYAL_BLACK("Royal Black", 0.08f, 0.085f, 0.11f, 64f),
    MATTE_GOLD("Matte Gold", 0.80f, 0.63f, 0.22f, 22f),
    METALLIC_WHITE("Metallic White", 0.94f, 0.94f, 0.96f, 80f),
}

enum class LicensePlate(val text: String, val priceCrore: Long) {
    SHERU_01("SHERU 01", 0L),
    ROYAL_786("ROYAL 786", 500L),
    DON_001("DON 001", 1_000L),
    EMPIRE_01("EMPIRE 01", 2_500L),
}

enum class UpgradeStat(val label: String, val maxLevel: Int, val baseCostCrore: Long) {
    ENGINE("Engine", 5, 300L),
    ACCELERATION("Acceleration", 5, 250L),
    TOP_SPEED("Top Speed", 5, 350L),
    ARMOR("Armor", 5, 400L),
    NITRO("Nitro", 5, 300L),
    TIRES("Tires", 5, 200L),
    BRAKES("Brakes", 5, 200L),
}

@Immutable
data class VehicleSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val priceCrore: Long,
    val baseSpeed: Float,
    val baseAccel: Float,
    val baseHandling: Float,
    val baseArmor: Float,
    val unlockChapter: Int,
    val defaultPaint: CarPaint,
    val shapeKind: Int, // 0=Sedan, 1=SUV, 2=Supercar, 3=Armored Boss SUV
)

@Immutable
data class DialogueLine(
    val speaker: String,
    val hindiText: String,
    val englishSubtitle: String,
    val removeSunglasses: Boolean = false,
)

@Immutable
data class AuctionLot(
    val id: String,
    val title: String,
    val description: String,
    val startingBid: Long,
    val reserveBid: Long,
    val modelKind: Int, // 0=Royal Crown, 1=Diamond Collection, 2=Gold Scepter, 3=Armored Key, 4=Imperial Seal
)

@Immutable
data class MissionSpec(
    val id: String,
    val chapter: Int,
    val numberInChapter: Int,
    val title: String,
    val summary: String,
    val type: MissionType,
    val lighting: LightingPreset,
    val costume: SheruCostume,
    val timeLimitSec: Int,
    val rewardCrore: Long,
    val rewardRep: Int,
    val enemyCount: Int = 0,
    val bossType: VillainType? = null,
    val checkpointCount: Int = 0,
    val clueCount: Int = 0,
    val hasRescueObjective: Boolean = false,
    val auctionLotId: String? = null,
    val introDialogue: DialogueLine,
    val victoryDialogue: DialogueLine,
    val vehicleId: String = "royal_sedan",
)

@Immutable
data class ChapterSpec(
    val number: Int,
    val title: String,
    val subtitle: String,
    val boss: VillainType,
    val lighting: LightingPreset,
    val missions: List<MissionSpec>,
)

@Immutable
data class CarUpgradeState(
    val levels: Map<UpgradeStat, Int> = UpgradeStat.entries.associateWith { 1 },
    val paint: CarPaint = CarPaint.ROYAL_BLACK,
    val plate: LicensePlate = LicensePlate.SHERU_01,
) {
    fun levelOf(stat: UpgradeStat): Int = levels[stat] ?: 1
    fun costFor(stat: UpgradeStat): Long {
        val lvl = levelOf(stat)
        return stat.baseCostCrore * lvl * lvl
    }
}

@Immutable
data class MissionProgress(
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestTimeSec: Int = 0,
)

@Immutable
data class AudioSettings(
    val masterVolume: Float = 0.85f,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.90f,
    val muted: Boolean = false,
    val voiceEnabled: Boolean = true,
)

@Immutable
data class SaveData(
    val version: Int = 3,
    val walletCrore: Long = 2_500L, // Starts at ₹2,500 Cr matching lobby HUD!
    val diamonds: Int = 250, // Starts at 250 Diamonds matching lobby HUD!
    val reputation: Int = 120,
    val unlockedChapters: Int = 1,
    val completedMissions: Map<String, MissionProgress> = emptyMap(),
    val ownedVehicles: Set<String> = setOf("royal_suv", "royal_sedan"),
    val selectedVehicleId: String = "royal_sedan",
    val ownedPlates: Set<LicensePlate> = setOf(LicensePlate.SHERU_01),
    val carStates: Map<String, CarUpgradeState> = mapOf(
        "royal_suv" to CarUpgradeState(paint = CarPaint.ROYAL_BLACK),
        "royal_sedan" to CarUpgradeState(paint = CarPaint.ROYAL_BLACK),
    ),
    val trophies: Set<String> = setOf("Return of the White Lion"),
    val lastDailyBonusDate: String = "",
    val dailyStreak: Int = 0,
    val selectedLighting: LightingPreset = LightingPreset.DAYLIGHT,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val audio: AudioSettings = AudioSettings(),
    val sunglassesOn: Boolean = true,
    val totalAuctionsWon: Int = 0,
    val totalRescues: Int = 0,
    val totalEnemiesDefeated: Int = 0,
    val cameraShakeEnabled: Boolean = true,
) {
    val donLevel: Int get() = (reputation / 100 + 1).coerceAtLeast(1)
}

@Immutable
data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val title: String,
    val netWorthCrore: Long,
    val reputation: Int,
    val isPlayer: Boolean = false,
)

@Immutable
data class MissionResult(
    val mission: MissionSpec,
    val victory: Boolean,
    val stars: Int,
    val earnedCrore: Long,
    val earnedRep: Int,
    val elapsedSec: Int,
    val headline: String,
    val subtitle: String,
    val triggersRecoveryNote: Boolean = false,
)

@Immutable
data class AuctionRivalState(
    val villain: VillainType,
    val balanceCrore: Long,
    val lastAction: String = "Observing",
    val active: Boolean = true,
)

@Immutable
data class AuctionSnapshot(
    val lot: AuctionLot,
    val currentBidCrore: Long,
    val currentLeader: String,
    val countdownSec: Float,
    val round: Int,
    val phase: String, // "BIDDING", "GOING_ONCE", "GOING_TWICE", "SOLD", "LOST"
    val history: List<String>,
    val rivals: List<AuctionRivalState>,
    val isPlayerLeading: Boolean,
    val gavelAnim: Float,
    val crowdEnergy: Float,
)

@Immutable
data class HudSnapshot(
    val sceneMode: SceneMode = SceneMode.MENU_SHOWCASE,
    val mission: MissionSpec? = null,
    val playerHp: Float = 100f,
    val playerMaxHp: Float = 100f,
    val ammo: Int = 12,
    val maxAmmo: Int = 12,
    val reloading: Boolean = false,
    val enemiesRemaining: Int = 0,
    val enemiesTotal: Int = 0,
    val cluesCollected: Int = 0,
    val cluesTotal: Int = 0,
    val checkpointsPassed: Int = 0,
    val checkpointsTotal: Int = 0,
    val rescuedPrince: Boolean = false,
    val bossName: String? = null,
    val bossHp: Float = 0f,
    val bossMaxHp: Float = 100f,
    val timeRemainingSec: Float = 120f,
    val speedKmh: Int = 0,
    val nitro: Float = 100f,
    val drifting: Boolean = false,
    val hornActive: Boolean = false,
    val distanceToGoal: Int = 0,
    val objectiveText: String = "",
    val interactPrompt: String? = null,
    val activeDialogue: DialogueLine? = null,
    val paused: Boolean = false,
    val auction: AuctionSnapshot? = null,
    val cameraPresetName: String = "Follow",
    val showOrientationHint: Boolean = false,
    val fpsEstimate: Int = 60,
    val comboCount: Int = 0,
)
