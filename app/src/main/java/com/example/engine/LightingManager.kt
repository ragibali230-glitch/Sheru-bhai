package com.example.engine

import android.opengl.GLES20
import com.example.data.LightingPreset

class LightingManager {
    data class EnvLight(
        val clearR: Float, val clearG: Float, val clearB: Float,
        val lightDirX: Float, val lightDirY: Float, val lightDirZ: Float,
        val lightR: Float, val lightG: Float, val lightB: Float,
        val skyR: Float, val skyG: Float, val skyB: Float,
        val groundR: Float, val groundG: Float, val groundB: Float,
        val fogR: Float, val fogG: Float, val fogB: Float,
        val fogDensity: Float,
        val lampEmissive: Float,
        val windowEmissive: Float,
        val wetAsphaltSpec: Float,
        val showRain: Boolean,
    )

    fun get(preset: LightingPreset): EnvLight = when (preset) {
        LightingPreset.DAYLIGHT -> EnvLight(
            clearR = 0.34f, clearG = 0.65f, clearB = 0.96f,
            lightDirX = 0.58f, lightDirY = 0.88f, lightDirZ = 0.48f,
            lightR = 1.05f, lightG = 0.98f, lightB = 0.86f,
            skyR = 0.62f, skyG = 0.78f, skyB = 0.96f,
            groundR = 0.36f, groundG = 0.32f, groundB = 0.24f,
            fogR = 0.62f, fogG = 0.80f, fogB = 0.96f,
            fogDensity = 0.0042f,
            lampEmissive = 0.08f,
            windowEmissive = 0.12f,
            wetAsphaltSpec = 0.38f,
            showRain = false,
        )
        LightingPreset.GOLDEN_HOUR -> EnvLight(
            clearR = 0.26f, clearG = 0.17f, clearB = 0.20f,
            lightDirX = 0.88f, lightDirY = 0.32f, lightDirZ = 0.36f,
            lightR = 1.0f, lightG = 0.68f, lightB = 0.32f,
            skyR = 0.52f, skyG = 0.34f, skyB = 0.38f,
            groundR = 0.18f, groundG = 0.13f, groundB = 0.10f,
            fogR = 0.54f, fogG = 0.32f, fogB = 0.22f,
            fogDensity = 0.0085f,
            lampEmissive = 0.65f,
            windowEmissive = 0.68f,
            wetAsphaltSpec = 0.28f,
            showRain = false,
        )
        LightingPreset.NIGHT -> EnvLight(
            clearR = 0.03f, clearG = 0.045f, clearB = 0.10f,
            lightDirX = -0.35f, lightDirY = 0.72f, lightDirZ = 0.58f,
            lightR = 0.78f, lightG = 0.82f, lightB = 1.0f,
            skyR = 0.19f, skyG = 0.23f, skyB = 0.38f,
            groundR = 0.11f, groundG = 0.09f, groundB = 0.08f,
            fogR = 0.05f, fogG = 0.07f, fogB = 0.14f,
            fogDensity = 0.0105f,
            lampEmissive = 1.0f,
            windowEmissive = 0.96f,
            wetAsphaltSpec = 0.35f,
            showRain = false,
        )
        LightingPreset.RAIN -> EnvLight(
            clearR = 0.05f, clearG = 0.07f, clearB = 0.12f,
            lightDirX = 0.25f, lightDirY = 0.82f, lightDirZ = 0.52f,
            lightR = 0.74f, lightG = 0.82f, lightB = 0.96f,
            skyR = 0.22f, skyG = 0.26f, skyB = 0.35f,
            groundR = 0.13f, groundG = 0.14f, groundB = 0.18f,
            fogR = 0.11f, fogG = 0.14f, fogB = 0.20f,
            fogDensity = 0.0155f,
            lampEmissive = 1.0f,
            windowEmissive = 0.88f,
            wetAsphaltSpec = 0.92f,
            showRain = true,
        )
    }

    fun apply(shader: ShaderProgram, preset: LightingPreset, camX: Float, camY: Float, camZ: Float): EnvLight {
        val env = get(preset)
        GLES20.glClearColor(env.clearR, env.clearG, env.clearB, 1f)
        GLES20.glUniform3f(shader.uLightDir, env.lightDirX, env.lightDirY, env.lightDirZ)
        GLES20.glUniform3f(shader.uLightColor, env.lightR, env.lightG, env.lightB)
        GLES20.glUniform3f(shader.uSkyColor, env.skyR, env.skyG, env.skyB)
        GLES20.glUniform3f(shader.uGroundColor, env.groundR, env.groundG, env.groundB)
        GLES20.glUniform3f(shader.uFogColor, env.fogR, env.fogG, env.fogB)
        GLES20.glUniform1f(shader.uFogDensity, env.fogDensity)
        GLES20.glUniform3f(shader.uCamPos, camX, camY, camZ)
        return env
    }
}
