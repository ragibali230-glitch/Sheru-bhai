package com.example.storage

import android.content.Context
import com.example.data.AudioSettings
import com.example.data.CarPaint
import com.example.data.CarUpgradeState
import com.example.data.GraphicsQuality
import com.example.data.LicensePlate
import com.example.data.LightingPreset
import com.example.data.MissionProgress
import com.example.data.SaveData
import com.example.data.UpgradeStat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SaveManager(context: Context) {
    private val prefs = context.getSharedPreferences("sheru_royal_empire_save", Context.MODE_PRIVATE)
    private val key = "save_v1"

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun load(): SaveData {
        val raw = prefs.getString(key, null) ?: return SaveData()
        return runCatching {
            val o = JSONObject(raw)
            val completedMap = mutableMapOf<String, MissionProgress>()
            val cObj = o.optJSONObject("completedMissions")
            if (cObj != null) {
                val keys = cObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val m = cObj.optJSONObject(k) ?: continue
                    completedMap[k] = MissionProgress(
                        completed = m.optBoolean("completed", false),
                        stars = m.optInt("stars", 0),
                        bestTimeSec = m.optInt("bestTimeSec", 0),
                    )
                }
            }

            val ownedVehicles = mutableSetOf("royal_suv", "royal_sedan")
            val ovArr = o.optJSONArray("ownedVehicles")
            if (ovArr != null) {
                for (i in 0 until ovArr.length()) {
                    ownedVehicles.add(ovArr.optString(i))
                }
            }

            val ownedPlates = mutableSetOf(LicensePlate.SHERU_01)
            val opArr = o.optJSONArray("ownedPlates")
            if (opArr != null) {
                for (i in 0 until opArr.length()) {
                    runCatching { ownedPlates.add(LicensePlate.valueOf(opArr.optString(i))) }
                }
            }

            val carStates = mutableMapOf<String, CarUpgradeState>()
            val csObj = o.optJSONObject("carStates")
            if (csObj != null) {
                val keys = csObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val co = csObj.optJSONObject(k) ?: continue
                    val levels = mutableMapOf<UpgradeStat, Int>()
                    val lo = co.optJSONObject("levels")
                    UpgradeStat.entries.forEach { st ->
                        levels[st] = (lo?.optInt(st.name, 1) ?: 1).coerceIn(1, st.maxLevel)
                    }
                    val paint = runCatching {
                        CarPaint.valueOf(co.optString("paint", CarPaint.ROYAL_BLACK.name))
                    }.getOrDefault(CarPaint.ROYAL_BLACK)
                    val plate = runCatching {
                        LicensePlate.valueOf(co.optString("plate", LicensePlate.SHERU_01.name))
                    }.getOrDefault(LicensePlate.SHERU_01)
                    carStates[k] = CarUpgradeState(levels = levels, paint = paint, plate = plate)
                }
            }
            if (!carStates.containsKey("royal_suv")) carStates["royal_suv"] = CarUpgradeState()
            if (!carStates.containsKey("royal_sedan")) carStates["royal_sedan"] = CarUpgradeState()

            val trophies = mutableSetOf<String>()
            val tArr = o.optJSONArray("trophies")
            if (tArr != null) {
                for (i in 0 until tArr.length()) trophies.add(tArr.optString(i))
            }
            if (trophies.isEmpty()) trophies.add("Return of the White Lion")

            val ao = o.optJSONObject("audio")
            val audio = AudioSettings(
                masterVolume = (ao?.optDouble("master", 0.85) ?: 0.85).toFloat().coerceIn(0f, 1f),
                musicVolume = (ao?.optDouble("music", 0.55) ?: 0.55).toFloat().coerceIn(0f, 1f),
                sfxVolume = (ao?.optDouble("sfx", 0.90) ?: 0.90).toFloat().coerceIn(0f, 1f),
                muted = ao?.optBoolean("muted", false) ?: false,
                voiceEnabled = ao?.optBoolean("voice", true) ?: true,
            )

            val savedVer = o.optInt("version", 1)
            val resolvedLighting = if (savedVer < 2) {
                LightingPreset.DAYLIGHT
            } else {
                runCatching {
                    LightingPreset.valueOf(o.optString("selectedLighting", LightingPreset.DAYLIGHT.name))
                }.getOrDefault(LightingPreset.DAYLIGHT)
            }

            SaveData(
                version = 3,
                walletCrore = o.optLong("walletCrore", 2_500L).coerceAtLeast(0L),
                diamonds = o.optInt("diamonds", 250).coerceAtLeast(0),
                reputation = o.optInt("reputation", 120).coerceAtLeast(0),
                unlockedChapters = o.optInt("unlockedChapters", 1).coerceIn(1, 5),
                completedMissions = completedMap,
                ownedVehicles = ownedVehicles,
                selectedVehicleId = o.optString("selectedVehicleId", "royal_sedan"),
                ownedPlates = ownedPlates,
                carStates = carStates,
                trophies = trophies,
                lastDailyBonusDate = o.optString("lastDailyBonusDate", ""),
                dailyStreak = o.optInt("dailyStreak", 0),
                selectedLighting = resolvedLighting,
                graphicsQuality = runCatching {
                    GraphicsQuality.valueOf(o.optString("graphicsQuality", GraphicsQuality.MEDIUM.name))
                }.getOrDefault(GraphicsQuality.MEDIUM),
                audio = audio,
                sunglassesOn = o.optBoolean("sunglassesOn", true),
                totalAuctionsWon = o.optInt("totalAuctionsWon", 0),
                totalRescues = o.optInt("totalRescues", 0),
                totalEnemiesDefeated = o.optInt("totalEnemiesDefeated", 0),
                cameraShakeEnabled = o.optBoolean("cameraShakeEnabled", true),
            )
        }.getOrElse { SaveData() }
    }

    fun save(data: SaveData) {
        runCatching {
            val o = JSONObject()
            o.put("version", data.version)
            o.put("walletCrore", data.walletCrore)
            o.put("diamonds", data.diamonds)
            o.put("reputation", data.reputation)
            o.put("unlockedChapters", data.unlockedChapters)

            val cObj = JSONObject()
            data.completedMissions.forEach { (id, prog) ->
                cObj.put(
                    id,
                    JSONObject()
                        .put("completed", prog.completed)
                        .put("stars", prog.stars)
                        .put("bestTimeSec", prog.bestTimeSec),
                )
            }
            o.put("completedMissions", cObj)

            o.put("ownedVehicles", JSONArray(data.ownedVehicles.toList()))
            o.put("selectedVehicleId", data.selectedVehicleId)
            o.put("ownedPlates", JSONArray(data.ownedPlates.map { it.name }))

            val csObj = JSONObject()
            data.carStates.forEach { (id, st) ->
                val lo = JSONObject()
                st.levels.forEach { (stat, lvl) -> lo.put(stat.name, lvl) }
                csObj.put(
                    id,
                    JSONObject()
                        .put("levels", lo)
                        .put("paint", st.paint.name)
                        .put("plate", st.plate.name),
                )
            }
            o.put("carStates", csObj)

            o.put("trophies", JSONArray(data.trophies.toList()))
            o.put("lastDailyBonusDate", data.lastDailyBonusDate)
            o.put("dailyStreak", data.dailyStreak)
            o.put("selectedLighting", data.selectedLighting.name)
            o.put("graphicsQuality", data.graphicsQuality.name)

            o.put(
                "audio",
                JSONObject()
                    .put("master", data.audio.masterVolume.toDouble())
                    .put("music", data.audio.musicVolume.toDouble())
                    .put("sfx", data.audio.sfxVolume.toDouble())
                    .put("muted", data.audio.muted)
                    .put("voice", data.audio.voiceEnabled),
            )
            o.put("sunglassesOn", data.sunglassesOn)
            o.put("totalAuctionsWon", data.totalAuctionsWon)
            o.put("totalRescues", data.totalRescues)
            o.put("totalEnemiesDefeated", data.totalEnemiesDefeated)
            o.put("cameraShakeEnabled", data.cameraShakeEnabled)

            prefs.edit().putString(key, o.toString()).apply()
        }
    }

    fun reset(): SaveData {
        prefs.edit().remove(key).apply()
        return SaveData()
    }
}
