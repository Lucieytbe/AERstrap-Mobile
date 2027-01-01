package com.aerstrap.mobile
import org.json.JSONObject
object FastFlags{
 val allowlist=setOf("DFIntCSGLevelOfDetailSwitchingDistance","DFIntCSGLevelOfDetailSwitchingDistanceL12","DFIntCSGLevelOfDetailSwitchingDistanceL23","DFIntCSGLevelOfDetailSwitchingDistanceL34","DFIntDebugFRMQualityLevelOverride","DFFlagTextureQualityOverrideEnabled","DFIntTextureQualityOverride","FIntDebugForceMSAASamples","FFlagDebugSkyGray","DFFlagDebugPauseVoxelizer","FIntFRMMaxGrassDistance","FIntFRMMinGrassDistance","FFlagDebugGraphicsPreferVulkan","FFlagDebugGraphicsPreferOpenGL","FFlagDebugGraphicsPreferD3D11","DFFlagDisableDPIScale","FFlagHandleAltEnterFullscreenManually","FIntGrassMovementReducedMotionFactor")
 val presets=mapOf("Test Ciel Gris (1 flag)" to mapOf("FFlagDebugSkyGray" to "true"),
  "Stable 60 A21s" to mapOf("DFIntDebugFRMQualityLevelOverride" to "2","DFFlagTextureQualityOverrideEnabled" to "true","DFIntTextureQualityOverride" to "1","FIntFRMMaxGrassDistance" to "24","FIntFRMMinGrassDistance" to "0","FIntDebugForceMSAASamples" to "1"),
  "Ultra low-end" to mapOf("DFIntDebugFRMQualityLevelOverride" to "1","DFFlagTextureQualityOverrideEnabled" to "true","DFIntTextureQualityOverride" to "0","FIntFRMMaxGrassDistance" to "0","FIntFRMMinGrassDistance" to "0","FFlagDebugSkyGray" to "true","DFFlagDebugPauseVoxelizer" to "true","FIntDebugForceMSAASamples" to "1"),
  "Equilibre" to mapOf("DFIntDebugFRMQualityLevelOverride" to "5","DFFlagTextureQualityOverrideEnabled" to "true","DFIntTextureQualityOverride" to "2","FIntFRMMaxGrassDistance" to "64","FIntFRMMinGrassDistance" to "8"),
  "Test Vulkan" to mapOf("FFlagDebugGraphicsPreferVulkan" to "true"),
  "Test OpenGL" to mapOf("FFlagDebugGraphicsPreferOpenGL" to "true"))
    fun toJson(flags: Map<String, String>): String {
        val o = JSONObject()
        flags.forEach { entry ->
            val k = entry.key
            val v = entry.value
            val value: Any = when (v) {
                "true" -> true
                "false" -> false
                else -> v.toIntOrNull() ?: v
            }
            o.put(k, value)
        }
        return o.toString(2)
    }

    fun parse(text: String): Map<String, String> {
        val o = JSONObject(text)
        val m = mutableMapOf<String, String>()
        o.keys().forEach { k ->
            m[k] = o.get(k).toString()
        }
        return m
    }

    fun check(flags: Map<String, String>): List<String> {
        return flags.keys.map { k ->
            if (k in allowlist) {
                "Allowliste 2025-09-29: $k"
            } else {
                "Ignore par Roblox / hors allowlist: $k"
            }
        }
    }

    data class Validation(
        val allowedKeys: List<String>,
        val unknownKeys: List<String>,
        val errors: List<String> = emptyList()
    ) {
        val valid: Boolean
            get() = errors.isEmpty() && unknownKeys.isEmpty() && allowedKeys.isNotEmpty()

        fun summary(): String {
            if (valid) {
                return "Validation allowlist : OK (" + allowedKeys.size + " flags)"
            }
            val reasons = mutableListOf<String>()
            if (allowedKeys.isEmpty() && unknownKeys.isEmpty()) {
                reasons.add("aucun flag")
            }
            if (unknownKeys.isNotEmpty()) {
                reasons.add("hors allowlist : " + unknownKeys.joinToString(", "))
            }
            reasons.addAll(errors)
            return "Validation allowlist : BLOQUÉ, " + reasons.joinToString(" ; ")
        }
    }

    fun validate(flags: Map<String, String>): Validation {
        val allowed = flags.keys.filter { k -> k in allowlist }
        val unknown = flags.keys.filter { k -> k !in allowlist }
        val errors = mutableListOf<String>()
        flags.forEach { entry ->
            if (entry.key.isBlank()) errors.add("clé vide")
            if (entry.value.isBlank()) {
                errors.add("valeur vide pour " + entry.key)
            }
        }
        return Validation(allowed, unknown, errors)
    }

    fun filtered(flags: Map<String, String>): Map<String, String> {
        return flags.filterKeys { k -> k in allowlist }
    }
}
