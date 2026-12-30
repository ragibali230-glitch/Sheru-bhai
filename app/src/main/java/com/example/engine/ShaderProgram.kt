package com.example.engine

import android.opengl.GLES20

/**
 * Custom OpenGL ES 2.0 PBR-inspired shader with:
 * - Hemisphere sky/ground ambient lighting
 * - Directional sun/moon key lighting with Blinn-Phong metallic specular
 * - Heroic Fresnel rim light (makes Sheru Bhai's white mane & gold chains pop)
 * - Distance atmospheric fog
 * - Wet reflective sheen modulation for Rain preset
 * - Self-illuminated emissive mode (headlights, windows, muzzle flash, crown glow)
 */
class ShaderProgram {
    var programId: Int = 0
        private set

    var aPosition = -1
    var aNormal = -1
    var aColor = -1

    var uMvp = -1
    var uModel = -1
    var uLightDir = -1
    var uLightColor = -1
    var uSkyColor = -1
    var uGroundColor = -1
    var uFogColor = -1
    var uFogDensity = -1
    var uCamPos = -1
    var uTint = -1
    var uSpecPower = -1
    var uSpecStrength = -1
    var uEmissive = -1
    var uRimStrength = -1
    var uAlpha = -1

    fun compile(): Boolean {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        if (vs == 0 || fs == 0) return false
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vs)
        GLES20.glAttachShader(programId, fs)
        GLES20.glLinkProgram(programId)
        val status = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            GLES20.glDeleteProgram(programId)
            programId = 0
            return false
        }
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")

        uMvp = GLES20.glGetUniformLocation(programId, "uMvp")
        uModel = GLES20.glGetUniformLocation(programId, "uModel")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uLightColor = GLES20.glGetUniformLocation(programId, "uLightColor")
        uSkyColor = GLES20.glGetUniformLocation(programId, "uSkyColor")
        uGroundColor = GLES20.glGetUniformLocation(programId, "uGroundColor")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uCamPos = GLES20.glGetUniformLocation(programId, "uCamPos")
        uTint = GLES20.glGetUniformLocation(programId, "uTint")
        uSpecPower = GLES20.glGetUniformLocation(programId, "uSpecPower")
        uSpecStrength = GLES20.glGetUniformLocation(programId, "uSpecStrength")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
        uRimStrength = GLES20.glGetUniformLocation(programId, "uRimStrength")
        uAlpha = GLES20.glGetUniformLocation(programId, "uAlpha")
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return true
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    fun dispose() {
        if (programId != 0) {
            GLES20.glDeleteProgram(programId)
            programId = 0
        }
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val ok = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;

            uniform mat4 uMvp;
            uniform mat4 uModel;

            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec3 vColor;

            void main() {
                vec4 worldPos = uModel * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize(mat3(uModel[0].xyz, uModel[1].xyz, uModel[2].xyz) * aNormal);
                vColor = aColor;
                gl_Position = uMvp * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;

            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec3 vColor;

            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uSkyColor;
            uniform vec3 uGroundColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCamPos;
            uniform vec3 uTint;
            uniform float uSpecPower;
            uniform float uSpecStrength;
            uniform float uEmissive;
            uniform float uRimStrength;
            uniform float uAlpha;

            void main() {
                vec3 baseColor = vColor * uTint;
                vec3 N = normalize(vWorldNormal);
                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 L = normalize(uLightDir);

                float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = mix(uGroundColor, uSkyColor, hemi);

                float diff = max(dot(N, L), 0.0);
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), uSpecPower) * uSpecStrength;

                // Subtle fill light from opposite horizon for crisp sculpting
                vec3 fillDir = normalize(vec3(-L.x, 0.35, -L.z));
                float fill = max(dot(N, fillDir), 0.0) * 0.25;

                // Fresnel rim lighting for luxury gold & white lion mane contrast
                float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * uRimStrength;

                vec3 lit = baseColor * (ambient + uLightColor * diff + uSkyColor * fill)
                         + uLightColor * spec
                         + mix(uSkyColor, uLightColor, 0.5) * rim;

                vec3 color = mix(lit, baseColor, uEmissive);

                // Smooth exponential distance fog
                float dist = length(uCamPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-uFogDensity * uFogDensity * dist * dist), 0.0, 1.0);
                color = mix(color, uFogColor, fogFactor * (1.0 - uEmissive * 0.45));

                gl_FragColor = vec4(color, uAlpha);
            }
        """
    }
}
